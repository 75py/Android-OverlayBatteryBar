#!/usr/bin/env python3
"""Draws the screenshots for Google Play into metadata/<language>/images/phoneScreenshots/.

Usage: render.py <directory with the parts of the screen>   (see README.md)
"""
import os
import pathlib
import sys

from playwright.sync_api import sync_playwright

ROOT = pathlib.Path(__file__).resolve().parent
APP = [("over-an-app", None)]
LOW = [("card setting", "low"), ("card", "preview-10")]
FULL = [("card setting", "full"), ("card", "preview-80")]
SCREEN = [("phone whole", "screen")]
PICTURES = {
    "ja-JP": [
        ("電池残量を\n細いバーで", "画面の一番上に、ずっと出ています", APP),
        ("減ってくると\n赤くなる", "何%から赤くするかは自分で決められます", LOW),
        ("充電を80%で\n止めてる人へ", "80%でバーがいっぱいになるようにもできます", FULL),
        ("太さも位置も\n変えられます", "どう見えるかは、その場で試せます", SCREEN),
    ],
    "en-US": [
        ("Battery level\nas a thin bar", "It stays at the very top of your screen", APP),
        ("Goes red when\nyou're running low", "You pick the percentage", LOW),
        ("Stop charging\nat 80%?", "You can make the bar full at 80%", FULL),
        ("Make it thicker\nor move it down", "See how it looks right there", SCREEN),
    ],
}


def main():
    parts = pathlib.Path(sys.argv[1]).resolve()
    with sync_playwright() as playwright:
        # CHROMIUM: a browser that is already there, instead of the one from "playwright install"
        browser = playwright.chromium.launch(executable_path=os.environ.get("CHROMIUM"))
        page = browser.new_page(viewport={"width": 1080, "height": 1920})
        for language, pictures in PICTURES.items():
            output = ROOT.parent / "metadata" / language / "images/phoneScreenshots"
            output.mkdir(parents=True, exist_ok=True)
            for number, (title, text, layers) in enumerate(pictures, 1):
                page.goto((ROOT / "template.html").as_uri())
                page.evaluate("show", {
                    "lang": language, "title": title, "text": text,
                    "parts": [[kind, name and (parts / language / f"{name}.png").as_uri()] for kind, name in layers],
                })
                page.screenshot(path=output / f"{number}.png")
        browser.close()


main()
