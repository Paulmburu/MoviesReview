#!/usr/bin/env python3
"""Retakes the README screenshots from the app installed on a running emulator.

    python3 screenshots/capture.py [adb serial]

Needs adb, Pillow and opencv-python, an emulator at 1080x2400 with a network connection, and an app built with a
TMDB key. It saves one film to the app's watchlist and removes it again. Display, theme, status bar and
network settings are put back at the end.
"""
import io
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path

import cv2
from PIL import Image

OUT = Path(__file__).parent
ADB = ["adb"] + (["-s", sys.argv[1]] if len(sys.argv) > 1 else [])
APP = "tk.paulmburu.moviesreview"


def adb(*args):
    return subprocess.run([*ADB, *args], check=True, capture_output=True).stdout


def shell(command):
    return adb("shell", command).decode()


def require_app():
    if not re.search(rf"ResumedActivity.*{APP}/", shell("dumpsys activity activities")):
        sys.exit("The app is not in front, so nothing more was tapped.")


def tap(label, exact=False):
    """Taps the first element whose text or description matches, scrolling down to find it."""
    pattern = re.escape(label) + ('"' if exact else "")
    for attempt in range(8):
        require_app()
        screen = adb("exec-out", "uiautomator", "dump", "/dev/tty").decode(errors="replace")
        for node in re.findall(r"<node[^>]*>", screen):
            if re.search(rf' (text|content-desc)="{pattern}', node):
                left, top, right, bottom = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node).groups())
                shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")
                time.sleep(1.5)
                return
        time.sleep(1) if attempt < 3 else scroll(900)
    sys.exit(f"Could not find {label!r} on the screen.")


def scroll(distance):
    require_app()
    shell(f"input swipe 540 1900 540 {1900 - distance} 600")
    time.sleep(1.2)


def back():
    require_app()
    shell("input keyevent 4")
    time.sleep(1.5)


def shot(name):
    require_app()
    image = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB")
    image.save(OUT / f"{name}.jpg", quality=85, optimize=True)
    print(name)


def start():
    shell(f"am force-stop {APP}")
    shell(f"am start -W -n {APP}/.MainActivity")
    time.sleep(5)


def status_bar():
    for command in ("enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false",
                    "network -e wifi show -e level 4 -e fully true", "network -e mobile hide",
                    "notifications -e visible false"):
        shell(f"am broadcast -a com.android.systemui.demo -e command {command}")


def open_film():
    require_app()
    shell("input tap 300 1000")  # The first poster in the carousel.
    time.sleep(4)


def phone():
    shell("cmd uimode night yes")
    start()
    shot("browse-dark")
    open_film()
    shot("film-dark")
    scroll(1500)
    shot("cast")
    back()

    shell("cmd uimode night no")
    start()
    shot("browse-light")
    open_film()
    shot("film-light")
    demo()
    tap("Search films")
    tap("Filters")
    tap("Science Fiction")
    tap("Highest rated")
    shot("filters")
    tap("Show films")
    time.sleep(3)
    shot("search")
    tap("Watchlist")
    shot("watchlist")


def demo():
    """Browses, opens a film, saves it, scrolls and goes back, as a 12 fps GIF."""
    start()
    recording = subprocess.Popen([*ADB, "shell", "screenrecord --time-limit 14 --size 540x1200 /sdcard/demo.mp4"])
    time.sleep(1.5)
    open_film()
    tap("Save", exact=True)
    scroll(1200)
    back()
    recording.wait()
    with tempfile.TemporaryDirectory() as folder:
        adb("pull", "/sdcard/demo.mp4", f"{folder}/demo.mp4")
        shell("rm /sdcard/demo.mp4")
        video, frames, due, image = cv2.VideoCapture(f"{folder}/demo.mp4"), [], 0, None
        while video.grab():
            at = video.get(cv2.CAP_PROP_POS_MSEC)
            while image and due < at:  # The recorder writes no frames while nothing moves.
                frames.append(image)
                due += 1000 / 12
            frame = cv2.cvtColor(video.retrieve()[1], cv2.COLOR_BGR2RGB)
            image = Image.fromarray(frame).resize((324, 720)).quantize(96, dither=Image.Dither.NONE)
        frames.append(image)
    frames[0].save(OUT / "demo.gif", save_all=True, append_images=frames[1:], duration=83, loop=0, optimize=True)
    print("demo")


def offline():
    shell("cmd connectivity airplane-mode enable")
    time.sleep(2)
    start()
    tap("Search", exact=True)
    time.sleep(3)
    shot("offline")
    shell("cmd connectivity airplane-mode disable")
    tap("Watchlist")
    tap("Remove")


def tablet():
    shell("wm size 2560x1600")
    shell("wm density 320")
    time.sleep(4)
    start()
    require_app()
    shell("input tap 420 800")
    time.sleep(4)
    shot("tablet")


def main():
    night = re.search(r"Night mode: (\w+)", shell("cmd uimode night")).group(1)
    demo_allowed = shell("settings get global sysui_demo_allowed").strip()
    try:
        shell("settings put global sysui_demo_allowed 1")
        status_bar()
        phone()
        offline()
        tablet()
    finally:
        shell("cmd connectivity airplane-mode disable")
        shell("wm size reset; wm density reset")
        shell(f"cmd uimode night {night}")
        shell("am broadcast -a com.android.systemui.demo -e command exit")
        shell("settings delete global sysui_demo_allowed" if demo_allowed == "null"
              else f"settings put global sysui_demo_allowed {demo_allowed}")


if __name__ == "__main__":
    main()
