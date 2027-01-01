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
        ("バッテリー残量を\n画面の上にバーで表示", "ほかのアプリを使っていても見えます", APP),
        ("残りが少ないと\n赤でお知らせ", "明るい赤が残り、暗い赤が減った分です", LOW),
        ("80%を\n満タンとして表示", "充電を80%で止めている人に", FULL),
        ("見え方を\n試しながら設定", "プレビューで、残量ごとの表示を確かめられます", SCREEN),
    ],
    "en-US": [
        ("Your battery level,\nalways on top", "A bar at the top of the screen, over other apps", APP),
        ("Turns red when\nthe battery is low", "Bright red is what is left, dark red is what is used", LOW),
        ("Full at 80%,\nif you like", "For those who stop charging at 80%", FULL),
        ("Try it while\nyou set it up", "The preview shows the bar at any battery level", SCREEN),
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
