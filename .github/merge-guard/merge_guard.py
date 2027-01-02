#!/usr/bin/env python3
"""Decides whether a pull request may be merged without asking the owner.

It runs from the main branch, never from the pull request, so a pull request cannot change the rules it is judged by.
It only reads. There are three results:

  not ready  The job fails. Tests failed or a review finding is open. Fix it, then push or re-run the failed jobs.
  owner      A job waits until the owner approves it in the "owner-approval" environment.
  auto       Nothing here needs the owner.

What is safe is listed below. Everything else needs the owner, so an unknown file never slips through.
"""
import json
import os
import re
import subprocess
import sys
import time
from urllib.parse import quote

WORKFLOW = ".github/workflows/merge-guard.yml"
ENVIRONMENT = "owner-approval"
CODEX = "chatgpt-codex-connector"
DEPENDABOT = "dependabot[bot]"
TESTS_LIMIT = 60 * 60  # Seconds to wait for the other checks.
CODEX_LIMIT = 30 * 60  # Seconds to wait for the review of the newest commit.

# Settings that reach neither the app nor its tests.
SAFE = re.compile(r"\.github/dependabot\.yml|(.+/)?\.gitignore")
# Tests may be added. Changing or removing what is there can loosen them.
TESTS = re.compile(r"(.+/)?src/(test|androidTest)/.+\.(kt|java)|acceptance/src/.+\.(kt|java)|acceptance/(CHECKLIST\.md|breaks\.json)")
# Words that can switch a test off, or let it pass on a second try, without removing a line.
LOOSENING = re.compile(r"ignore|disabled|assum|retry|retries|repeat|attempt|catch|skip|flaky|timeout|sleep|\breturn\b", re.I)
# What Dependabot may change on its own.
VERSIONS = re.compile(r"\.github/workflows/.+\.ya?ml|(.+/)?(build|settings)\.gradle(\.kts)?|gradle/.+|gradlew(\.bat)?")

# Only for the explanation. The first match wins.
KINDS = [
    (r"(.+/)?AndroidManifest\.xml", "permissions or other manifest entries"),
    (r"(.+/)?metadata/.+|store-assets/.+", "store page or release notes"),
    (r"(.+/)?src/[^/]+/res/.+", "screens or texts in the app"),
    (TESTS.pattern + r"|acceptance/.+|scripts/.+|(.+/)?src/(test|androidTest)/.+", "existing tests were changed or removed"),
    (r".+\.(md|txt)|LICENSE", "documents"),
    (r"\.github/.+", "CI or the merge rules"),
    (r"(.+/)?src/.+", "app code"),
    (r".+\.gradle(\.kts)?|gradle.*", "build or dependencies"),
]


def api(path):
    out = subprocess.run(["gh", "api", path], check=True, capture_output=True, text=True).stdout
    return json.loads(out)


def pages(path, key=None):
    items, page = [], 1
    while True:
        part = api(f"{path}{'&' if '?' in path else '?'}per_page=100&page={page}")
        part = part[key] if key else part
        items += part
        if len(part) < 100:
            return items
        page += 1


def review_threads(repo, number):
    """Review threads started by Codex, as (resolved, outdated, path)."""
    query = """query($owner:String!,$name:String!,$number:Int!,$after:String){
      repository(owner:$owner,name:$name){pullRequest(number:$number){reviewThreads(first:100,after:$after){
        pageInfo{hasNextPage endCursor}
        nodes{isResolved isOutdated path comments(first:1){nodes{author{login}}}}}}}}"""
    owner, name = repo.split("/")
    found, after = [], None
    while True:
        args = ["gh", "api", "graphql", "-f", f"query={query}", "-f", f"owner={owner}", "-f", f"name={name}", "-F", f"number={number}"]
        args += ["-f", f"after={after}"] if after else []
        data = json.loads(subprocess.run(args, check=True, capture_output=True, text=True).stdout)
        threads = data["data"]["repository"]["pullRequest"]["reviewThreads"]
        for node in threads["nodes"]:
            first = node["comments"]["nodes"]
            if first and (first[0]["author"] or {}).get("login", "").startswith(CODEX):
                found.append((node["isResolved"], node["isOutdated"], node["path"]))
        if not threads["pageInfo"]["hasNextPage"]:
            return found
        after = threads["pageInfo"]["endCursor"]


def kind(path):
    return next((text for pattern, text in KINDS if re.fullmatch(pattern, path)), "a file the rules do not know")


def file_reason(file, dependabot):
    """Why this file needs the owner, or None."""
    path, status = file["filename"], file["status"]
    if dependabot:
        return None if VERSIONS.fullmatch(path) and status == "modified" else kind(path)
    if SAFE.fullmatch(path) and status in ("added", "modified"):
        return None
    if TESTS.fullmatch(path):
        if status == "added":
            return None
        if status == "modified" and file["deletions"] == 0 and file.get("patch"):
            added = [line[1:] for line in file["patch"].splitlines() if line.startswith("+")]
            words = sorted({m.group().lower() for line in added for m in LOOSENING.finditer(line)})
            return f"added lines that may loosen a test ({', '.join(words)})" if words else None
    return kind(path)


def file_reasons(files, dependabot):
    grouped = {}
    for file in files:
        reason = file_reason(file, dependabot)
        if reason:
            grouped.setdefault(reason, []).append(file["filename"])
    return [f"{reason}: {', '.join(f'`{p}`' for p in paths[:5])}{' and more' if len(paths) > 5 else ''}"
            for reason, paths in grouped.items()]


def run_result(runs, head):
    """Looks at the workflow runs of a pull request. Returns (unfinished, failed, reasons for the owner)."""
    newest = {}
    for run in runs:
        if run["head_sha"] == head:
            key = (run["path"], run["event"])
            if key not in newest or run["id"] > newest[key]["id"]:
                newest[key] = run
    unfinished = [r["name"] for r in newest.values() if r["status"] != "completed"]
    failed = [r["name"] for r in newest.values()
              if r["status"] == "completed" and r["conclusion"] not in ("success", "skipped", "neutral")]
    reasons = []
    again = sorted({r["name"] for r in newest.values() if r["run_attempt"] > 1})
    if again:
        reasons.append(f"passed only after a re-run: {', '.join(again)}")
    before = sorted({r["name"] for r in runs if r not in newest.values() and r["conclusion"] in ("failure", "timed_out")})
    if before:
        reasons.append(f"failed earlier in this pull request, so check that the cause is known: {', '.join(before)}")
    return unfinished, failed, reasons


def codex_done(comments, head):
    """Whether Codex has finished its review of this commit."""
    for comment in comments:
        if comment["user"]["login"] == f"{CODEX}[bot]":
            found = re.search(r"codex-review-state:v1 (\{.*?\}) -->", comment["body"])
            review = json.loads(found.group(1)).get("code_review") if found else None
            if review and review.get("commit_sha") == head and review.get("status") == "completed":
                return True
    return False


def thread_result(threads):
    """Returns (number of open findings, reasons for the owner)."""
    unresolved = sum(not resolved for resolved, _, _ in threads)
    skipped = sorted({path for resolved, outdated, path in threads if resolved and not outdated})
    if skipped:
        return unresolved, ["a Codex finding was closed but the lines it is about did not change: "
                            + ", ".join(f"`{p}`" for p in skipped)]
    return unresolved, []


def only_dependabot(pull, commits):
    return pull["user"]["login"] == DEPENDABOT and all(
        (c["author"] or {}).get("login") == DEPENDABOT and c["commit"]["verification"]["verified"] for c in commits)


def small_update(messages, files):
    """Whether Dependabot's own notes say that every library got a minor or patch update. Actions may also be major,
    because they never reach the app and the tests run with them."""
    if all(file["filename"].startswith(".github/workflows/") for file in files):
        return True
    text = "\n".join(messages)
    libraries = len(re.findall(r"^- dependency-name:", text, re.M))
    small = len(re.findall(r"^  update-type: version-update:semver-(?:minor|patch)$", text, re.M))
    return 0 < libraries == small


def finish(result, lines):
    titles = {"not-ready": "Not ready", "owner": "The owner decides", "auto": "No approval needed"}
    text = f"## {titles[result]}\n\n" + "\n".join(f"- {line}" for line in lines) + "\n"
    print(text)
    if "GITHUB_STEP_SUMMARY" in os.environ:
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as file:
            file.write(text)
        with open(os.environ["GITHUB_OUTPUT"], "a") as file:
            file.write(f"result={result}\n")
    sys.exit(1 if result == "not-ready" else 0)


def check_environment(repo):
    """A missing environment would be created without protection and let everything through."""
    try:
        environment = api(f"repos/{repo}/environments/{ENVIRONMENT}")
    except subprocess.CalledProcessError:
        finish("not-ready", [f"The `{ENVIRONMENT}` environment does not exist."])
    reviewers = [r for rule in environment["protection_rules"] for r in rule.get("reviewers", [])]
    if not reviewers or environment.get("can_admins_bypass", True):
        finish("not-ready", [f"The `{ENVIRONMENT}` environment needs a required reviewer and no bypass for administrators."])


def main():
    repo, number, head = os.environ["GITHUB_REPOSITORY"], os.environ["PULL_NUMBER"], os.environ["HEAD_SHA"]
    check_environment(repo)
    pull = api(f"repos/{repo}/pulls/{number}")
    main_branch = pull["base"]["repo"]["default_branch"]
    if pull["head"]["sha"] != head:
        finish("not-ready", ["There is a newer commit. Its own run decides."])
    if pull["base"]["ref"] != main_branch:
        finish("not-ready", [f"This does not go into `{main_branch}`. Re-run this after changing the base branch."])
    commits = pages(f"repos/{repo}/pulls/{number}/commits")
    dependabot = only_dependabot(pull, commits)

    required = {check["context"] for rule in api(f"repos/{repo}/rules/branches/{main_branch}")
                if rule["type"] == "required_status_checks"
                for check in rule["parameters"]["required_status_checks"]} - {"merge-guard"}
    start = time.time()
    while True:
        waited = time.time() - start
        query = f"branch={quote(pull['head']['ref'], safe='')}&created={quote('>=' + pull['created_at'])}"
        runs = [r for r in pages(f"repos/{repo}/actions/runs?{query}", "workflow_runs")
                if not r["path"].startswith(WORKFLOW) and r["event"].startswith("pull_request")]
        unfinished, failed, reasons = run_result(runs, head)
        present = {c["name"] for c in pages(f"repos/{repo}/commits/{head}/check-runs", "check_runs") if c["status"] == "completed"}
        reviewed = dependabot or codex_done(pages(f"repos/{repo}/issues/{number}/comments"), head)
        if failed:
            finish("not-ready", [f"Failed: {', '.join(failed)}"])
        tests_done = not unfinished and required <= present
        if tests_done and (reviewed or waited > CODEX_LIMIT):
            break
        if waited > TESTS_LIMIT:
            finish("not-ready", ["The other checks did not finish in time. Re-run this when they are done."])
        time.sleep(30)

    unresolved, more = thread_result(review_threads(repo, number))
    if unresolved:
        finish("not-ready", [f"Open Codex findings: {unresolved}. Fix them and resolve the threads, then re-run this."])
    reasons += more
    if not reviewed:
        reasons.append("Codex did not review the newest commit")
    if not dependabot and pull["user"]["login"] != pull["base"]["repo"]["owner"]["login"]:
        reasons.append("it comes from someone else")
    files = pages(f"repos/{repo}/pulls/{number}/files")
    if len(files) != pull["changed_files"]:
        reasons.append("too many files to check")
    if dependabot and not small_update([c["commit"]["message"] for c in commits], files):
        reasons.append("a major version of a library, or an update of unknown size")
    reasons += file_reasons(files, dependabot)
    if reasons:
        finish("owner", reasons)
    finish("auto", ["Only files that are safe to merge without the owner, every check passed the first time, and no Codex finding is left."])


if __name__ == "__main__":
    main()
