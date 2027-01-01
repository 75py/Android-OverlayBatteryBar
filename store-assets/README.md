# Screenshots for Google Play

`metadata/<language>/images/phoneScreenshots/` holds the finished pictures, 1080 x 1920. After a change to the
settings screen, draw them again from the code. No emulator is needed:

```
./gradlew :app:testPlayDebugUnitTest --tests '*StoreScreenshotTest' -PstoreScreenshots=/tmp/parts
python3 store-assets/render.py /tmp/parts
```

- `StoreScreenshotTest` draws the parts of the screen, in Japanese and English, always with the same settings.
- `render.py` holds the headlines and says which part goes where. It needs Python Playwright with Chromium
  (`pip install playwright && playwright install chromium`, or `CHROMIUM=<path>`) and the font Noto Sans CJK.
- `template.html` holds the look, so new pictures keep it.

The first picture shows the bar over a drawing of another app. The others show the real settings screen.
