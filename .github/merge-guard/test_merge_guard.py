import unittest

from merge_guard import codex_done, file_reasons, run_result, small_update, thread_result


def changed(path, deletions=0, patch="+ok()", status="modified"):
    return {"filename": path, "status": status, "deletions": deletions, "patch": patch}


def run(number, sha="new", conclusion="success", attempt=1, status="completed"):
    return {"id": number, "name": "Tests", "path": "a.yml", "event": "pull_request", "head_sha": sha,
            "conclusion": conclusion, "status": status, "run_attempt": attempt}


class Files(unittest.TestCase):
    TEST = "acceptance/src/main/java/AcceptanceTest.kt"

    def owner(self, *files, dependabot=False):
        return bool(file_reasons(files, dependabot))

    def test_settings_that_reach_nothing_are_safe(self):
        self.assertFalse(self.owner(changed(".github/dependabot.yml", deletions=3)))

    def test_every_other_file_needs_the_owner(self):
        for path in ("README.md", "AGENTS.md", "metadata/ja-JP/changelogs/7.txt", "app/src/main/AndroidManifest.xml",
                     "app/src/main/res/values/strings.xml", "app/src/main/java/A.kt", "app/build.gradle", "new.thing",
                     ".github/workflows/merge-guard.yml", ".github/merge-guard/merge_guard.py"):
            self.assertTrue(self.owner(changed(path)), path)

    def test_one_file_is_enough_to_stop(self):
        self.assertTrue(self.owner(changed(".github/dependabot.yml"), changed("README.md")))

    def test_tests_may_only_grow(self):
        self.assertFalse(self.owner(changed(self.TEST)))
        self.assertFalse(self.owner(changed(self.TEST, status="added", patch="+repeat(3) {}")))
        self.assertTrue(self.owner(changed(self.TEST, deletions=1)))
        self.assertTrue(self.owner(changed(self.TEST, status="removed")))
        self.assertTrue(self.owner(changed(self.TEST, patch=None)))

    def test_added_lines_that_loosen_a_test_need_the_owner(self):
        for line in ("+@Ignore", "+repeat(3) {", "+assumeTrue(ready)", "+} catch (e: Error) {"):
            self.assertTrue(self.owner(changed(self.TEST, patch=line)), line)

    def test_dependabot_may_change_versions_only(self):
        self.assertFalse(self.owner(changed("app/build.gradle", 1), changed(".github/workflows/test.yml", 1), dependabot=True))
        self.assertTrue(self.owner(changed("app/src/main/AndroidManifest.xml"), dependabot=True))

    def test_a_major_library_needs_the_owner_whatever_the_branch_is_called(self):
        def note(*sizes):
            return ["\n".join(f"- dependency-name: a{i}\n  update-type: version-update:semver-{s}" for i, s in enumerate(sizes))]
        library, action = [changed("app/build.gradle")], [changed(".github/workflows/test.yml")]
        self.assertTrue(small_update(note("minor", "patch"), library))
        self.assertFalse(small_update(note("minor", "major"), library))
        self.assertFalse(small_update(["- dependency-name: a"], library))
        self.assertFalse(small_update(["Bump a"], library))
        self.assertTrue(small_update(note("major"), action))


class Runs(unittest.TestCase):
    def test_passed_the_first_time(self):
        self.assertEqual(([], [], []), run_result([run(1)], "new"))

    def test_waits_and_fails(self):
        self.assertEqual(["Tests"], run_result([run(1, status="in_progress", conclusion=None)], "new")[0])
        self.assertEqual(["Tests"], run_result([run(1, conclusion="failure")], "new")[1])

    def test_a_pass_after_a_failure_needs_the_owner(self):
        self.assertTrue(run_result([run(1, attempt=2)], "new")[2])
        self.assertTrue(run_result([run(1, conclusion="failure"), run(2)], "new")[2])
        self.assertTrue(run_result([run(1, sha="old", conclusion="failure"), run(2)], "new")[2])

    def test_a_run_replaced_by_a_newer_commit_is_fine(self):
        self.assertFalse(run_result([run(1, sha="old", conclusion="cancelled"), run(2)], "new")[2])


class Codex(unittest.TestCase):
    def comment(self, sha, login="chatgpt-codex-connector[bot]"):
        state = '{"code_review":{"commit_sha":"%s","status":"completed"},"security_review":{"status":null}}' % sha
        return {"user": {"login": login}, "body": f"<!-- codex-review-state:v1 {state} -->"}

    def test_only_a_review_of_the_newest_commit_counts(self):
        self.assertTrue(codex_done([self.comment("new")], "new"))
        self.assertFalse(codex_done([self.comment("old")], "new"))
        self.assertFalse(codex_done([self.comment("new", login="75py")], "new"))
        self.assertFalse(codex_done([], "new"))

    def test_threads(self):
        self.assertEqual((0, []), thread_result([(True, True, "a")]))
        self.assertEqual(1, thread_result([(False, False, "a")])[0])
        self.assertTrue(thread_result([(True, False, "a")])[1])


if __name__ == "__main__":
    unittest.main()
