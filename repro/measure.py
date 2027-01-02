"""Shows the bar with and without battery saver, before and after the fix. No demo mode, which would hide how battery saver draws the status bar."""
import io, json, os, re, subprocess, sys, time
from PIL import Image
P = "com.nagopy.android.overlaybatterybar.foss"
API = sys.argv[1]; LEVEL = int(API.split(".")[0]); OUT = f"results/{API}"
os.makedirs(OUT, exist_ok=True)

def sh(c, t=60):
    return subprocess.run(["adb", "shell", c], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=t).stdout.decode(errors="replace")

def shot():
    return Image.open(io.BytesIO(subprocess.run(["adb", "exec-out", "screencap -p"], stdout=subprocess.PIPE, timeout=60).stdout[:])).convert("RGB")

def bar(im):
    """Top row, left end and right end of the first long bright line."""
    w, h = im.size; px = im.load()
    for y in range(0, 260):
        best = (0, 0, 0); start = None
        for x in range(w + 1):
            bright = x < w and min(px[x, y]) > 200
            if bright and start is None: start = x
            if not bright and start is not None:
                best = max(best, (x - start, start, x)); start = None
        if best[0] > 300: return {"top": y, "left": best[1], "right": best[2], "screen": [w, h]}
    return {"top": None, "screen": [w, h]}

def window():
    w = sh("dumpsys window windows")
    i = [m.start() for m in re.finditer(r"  Window #", w)] + [len(w)]
    for a, b in zip(i, i[1:]):
        s = w[a:b]
        if P in s and ("APPLICATION_OVERLAY" in s or "ty=2038" in s):
            return re.findall(r"(?:mFrame|[^a-zA-Z]frame)=(\[[^ ]*\])", s)[:1]

rows = []
def record(name):
    time.sleep(4)
    im = shot(); im.save(f"{OUT}/{name}.png")
    r = dict(name=name, **bar(im), window=window(), status=im.getpixel((im.size[0] // 2, 12)))
    rows.append(r); print(json.dumps(r), flush=True)

def center(res):
    for _ in range(8):
        sh("uiautomator dump /data/local/tmp/u.xml")
        m = re.search(rf'resource-id="{re.escape(P)}:id/{res}"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', sh("cat /data/local/tmp/u.xml"))
        if m:
            a, b, c, d = map(int, m.groups()); return (a + c) // 2, (b + d) // 2
        time.sleep(2)
    raise SystemExit(f"{res} is not on the screen")

def tap(res): sh("input tap %d %d" % center(res))

def saver(on):
    want = "1" if on else "0"
    for _ in range(20):
        sh(f"cmd power set-mode {want}"); time.sleep(1)
        if (sh("settings get global low_power").strip() == "1") == on: return
    raise SystemExit("battery saver does not change")

def rotate(r):
    sh(f"settings put system accelerometer_rotation 0; settings put system user_rotation {r}"); time.sleep(4)

def emu(*a): print(a, subprocess.run(["adb", "emu", *a], stdout=subprocess.PIPE).stdout)

emu("power", "capacity", "100"); emu("power", "ac", "off"); emu("power", "status", "discharging")
sh("dumpsys battery unplug; dumpsys battery set level 100; svc power stayon true; settings put system screen_off_timeout 1800000")
for v in ("before", "after"):
    print(subprocess.run(["adb", "install", "-r", f"apks/{v}.apk"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT).stdout)
    sh(f"pm clear {P}"); time.sleep(3)
    sh(f"appops set {P} SYSTEM_ALERT_WINDOW allow; pm grant {P} android.permission.POST_NOTIFICATIONS")
    for screen in (("cover", "inner") if LEVEL >= 36 else ("phone",)):
        if LEVEL >= 36: emu("fold" if screen == "cover" else "unfold"); time.sleep(5); sh("input keyevent WAKEUP")
        sh(f"am start -n {P}/com.nagopy.android.overlaybatterybar.MainActivity"); time.sleep(4)
        if screen != "inner": tap("switch_battery_bar")
        for r, way in ((0, "portrait"), (1, "landscape"), (3, "landscape-other-way")):
            if LEVEL < 36 and r: continue
            rotate(r)
            for on in (False, True):
                saver(on); record(f"{v}-{screen}-{way}-{'saver' if on else 'normal'}")
            saver(False)
        rotate(0)
    if v == "before" and LEVEL >= 36:
        emu("fold"); time.sleep(5); sh("input keyevent WAKEUP"); sh(f"am start -n {P}/com.nagopy.android.overlaybatterybar.MainActivity")
        tap("switch_show_on_status_bar"); record("before-cover-portrait-setting-below-normal")
json.dump(rows, open(f"{OUT}/rows.json", "w"), indent=1)
