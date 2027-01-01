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
        ("バッテリー残量を\n画面上部に表示", APP),
        ("残量が少ない\nときは赤色", LOW),
        ("充電上限\n80%に対応", FULL),
        ("太さと位置の\n変更", SCREEN),
    ],
    "en-US": [
        ("Battery\nlevel bar", APP),
        ("Red\nwhen low", LOW),
        ("Charge limit\nsupport", FULL),
        ("Thickness\nand position", SCREEN),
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
            for number, (title, layers) in enumerate(pictures, 1):
                page.goto((ROOT / "template.html").as_uri())
                page.evaluate("show", {
                    "lang": language, "title": title,
                    "parts": [[kind, name and (parts / language / f"{name}.png").as_uri()] for kind, name in layers],
                })
                page.screenshot(path=output / f"{number}.png")
        browser.close()


main()
