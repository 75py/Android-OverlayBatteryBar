#!/usr/bin/env python3
"""Checks that the battery bar follows the battery and comes back by itself after a restart.

The battery of a running emulator can only be changed from outside of the device, and a restart ends
the tests in acceptance/, so this one runs outside of them. Run it after them:
they set the dark wallpaper that makes the white bar visible.
"""
import os
import pathlib
import re
import shutil
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

FLAVOR = os.environ["ACCEPTANCE_FLAVOR"]
APP = "com.nagopy.android.overlaybatterybar" + (".foss" if FLAVOR == "foss" else "")
NAME = "barFollowsTheBatteryAndComesBackAfterARestart"
ADB = os.path.join(os.environ["ANDROID_HOME"], "platform-tools", "adb")
root = pathlib.Path(__file__).resolve().parent.parent
output = root / "acceptance/build/outputs/restart"
shots = 0


def adb(*args, timeout=60):
    run = subprocess.run([ADB, *args], capture_output=True, timeout=timeout)
    if run.returncode:
        raise AssertionError(f"adb {' '.join(args)}: {run.stdout[-500:]}{run.stderr[-500:]}")
    return run.stdout


def shell(command):
    return adb("shell", command).decode()


def wait(what, condition, seconds=60):
    end = time.time() + seconds
    while time.time() < end:
        if condition():
            return
        time.sleep(1)
    raise AssertionError(f"Did not happen in {seconds} s: {what}")


def screencap(*options):
    """The display in use: a foldable has two."""
    for _ in range(5):
        displays = re.findall(r'DisplayDeviceInfo\{.*?uniqueId="local:(\d+)".*?, state (\w+)', shell("dumpsys display"))
        display = next((name for name, state in displays if state == "ON"), None)
        if display:
            break
        # Nobody touched the screen for a while, such as during a slow installation.
        shell("input keyevent KEYCODE_WAKEUP")
        shell("wm dismiss-keyguard")
        time.sleep(2)
    else:
        raise AssertionError(f"No display is on: {displays}")
    return adb("exec-out", "screencap", "-d", display, *options)


def fix_status_bar():
    """The same status bar each time, so that the screenshots of two runs can be compared."""
    for demo in (
        "enter",
        "clock -e hhmm 1200",
        "network -e wifi show -e level 4 -e fully true -e mobile hide",
        "battery -e level 100 -e plugged false",
        "notifications -e visible false",
    ):
        adb("shell", f"am broadcast -a com.android.systemui.demo -e command {demo}")


def screenshot(step):
    global shots
    shots += 1
    fix_status_bar()
    time.sleep(2)
    picture = screencap("-p")
    if not picture:
        raise AssertionError(f"Empty screenshot: {step}")
    (output / f"{NAME}-{shots:02d}-{step}.png").write_bytes(picture)


def nodes():
    """What is on the screen. Empty while the screen is still moving, because the dump writes no file then."""
    xml = shell("f=/data/local/tmp/screen.xml; rm -f $f; uiautomator dump $f > /dev/null 2>&1; cat $f 2> /dev/null; true")
    return list(ET.fromstring(xml).iter("node")) if xml.strip() else []


def tap_if_shown(text, shown):
    for node in shown:
        if node.get("text").lower() == text.lower() and node.get("enabled") == "true":
            left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
            shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")
            return True
    return False


def tap(text):
    wait(f"{text} on the screen", lambda: tap_if_shown(text, nodes()), 30)


def leave_dialog_of_another_app():
    """A busy emulator can say that the launcher isn't responding. That dialog darkens the bar."""
    shown = nodes()
    titles = [node.get("text") for node in shown if node.get("text").endswith("isn't responding")]
    if titles and not any("Overlay Battery Bar" in title for title in titles):
        print(f"{titles[0]}: Wait")
        tap_if_shown("Wait", shown)


def bar_share():
    """How much of the third row of the screen is nearly white."""
    raw = screencap()
    width, height = struct.unpack("<II", raw[:8])
    row = raw[len(raw) - width * height * 4:][2 * width * 4:][: width * 4]
    longest = current = 0
    for x in range(width):
        current = current + 1 if min(row[x * 4: x * 4 + 3]) > 200 else 0
        longest = max(longest, current)
    print(f"{longest} of {width} pixels")
    return longest / width


def bar_is_half():
    """The battery is at 50%. The bar leaves out the rounded corners, so it is a little shorter."""
    return 0.35 <= bar_share() <= 0.51


def test():
    apk = next((root / "app/build/outputs/apk" / FLAVOR / "acceptance").glob("*.apk"))
    # Google Play's check of the APK asks a server, and once kept the installation waiting for over a minute.
    shell("settings put global verifier_verify_adb_installs 0")
    adb("install", "-r", str(apk), timeout=180)
    shell(f"pm clear {APP}")
    shell(f"appops set {APP} SYSTEM_ALERT_WINDOW allow")
    shell(f"pm grant {APP} android.permission.POST_NOTIFICATIONS")
    shell(f"monkey -p {APP} -c android.intent.category.LAUNCHER 1")
    tap("Show battery bar")
    shell("input keyevent KEYCODE_HOME")
    wait("the bar before the restart", bar_is_half)
    screenshot("battery-50")
    adb("emu", "power", "capacity", "80")
    wait("the bar at 80%", lambda: 0.56 <= bar_share() <= 0.81)
    screenshot("battery-80")
    adb("emu", "power", "capacity", "20")
    wait("the bar at 20%", lambda: 0.1 <= bar_share() <= 0.21)
    screenshot("battery-20")
    adb("emu", "power", "capacity", "50")
    wait("the bar at 50% again", bar_is_half)

    before = shell("cat /proc/sys/kernel/random/boot_id")
    adb("reboot")

    def restarted():
        try:
            run = subprocess.run(
                [ADB, "shell", "getprop sys.boot_completed; cat /proc/sys/kernel/random/boot_id"],
                capture_output=True, text=True, timeout=20,
            )
        except subprocess.TimeoutExpired:
            return False  # A command that was sent while the device goes down can get no answer. Ask again.
        lines = run.stdout.split()
        return len(lines) == 2 and lines[0] == "1" and lines[1] != before.strip()

    wait("the restart", restarted, 240)
    shell("wm dismiss-keyguard")
    shell("input keyevent KEYCODE_HOME")

    def bar_is_back():
        if bar_is_half():
            return True
        leave_dialog_of_another_app()
        return False

    # Nobody opened the app after the restart.
    wait("the bar after the restart", bar_is_back, 120)
    screenshot("after-the-restart")


shutil.rmtree(output, ignore_errors=True)
output.mkdir(parents=True)
start, problem = time.time(), None
try:
    test()
except Exception as e:  # Every problem goes into the report.
    problem = f"{type(e).__name__}: {e}"
    try:
        screenshot("failed")
        (output / f"{NAME}-log.txt").write_text(
            shell("logcat -d -s ActivityManager:W ActivityTaskManager:W AndroidRuntime BroadcastQueue:W")[-20000:]
        )
    except Exception as second:
        print(f"No screenshot or log: {second}")
suite = ET.Element("testsuite")
case = ET.SubElement(suite, "testcase", name=NAME, time=f"{time.time() - start:.1f}")
if problem:
    ET.SubElement(case, "failure").text = problem
ET.ElementTree(suite).write(output / "TEST-restart.xml")
sys.exit(problem)
