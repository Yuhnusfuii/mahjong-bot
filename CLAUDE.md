# CLAUDE.md: AI handoff for `mahjong-bot`

Android app `com.mahjongbot.app`: plays a mahjong pair matching game (tray with 4 slots) from screenshots, using accessibility
taps and a floating panel. User-facing strings are bilingual **Vietnamese / English**. Reply to the user in Vietnamese.

## Build & test

```bash
export JAVA_HOME="C:\Program Files\Android\openjdk\jdk-21.0.8"
./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug    # -> app/build/outputs/apk/debug/app-debug.apk
./gradlew -q :core:look -Pmain=com.mahjongbot.core.WatchKt        # mains of the tests, see below
```

The tests let the bot play drawn games and take minutes if an emulator runs at the same time.

`tools/fake-game.html` is the game as a web page (`#0` level 2 of the video, `#1` three layers). To try the installed app: serve
`tools/`, `adb reverse` the port, open it in Chrome on an emulator, tap an empty place (full screen), press Auto. Start the
emulator with `-no-snapshot -gpu swiftshader_indirect`; loading its snapshot crashes it.

## Map

| Path | Role |
|---|---|
| `core/` (plain JVM) | `vision/ScreenReader` screenshot → tiles, covered fragments, tray, dialog buttons; `vision/Face` compares what is printed on tiles; `vision/Shuffle` the shuffle button; `vision/Flowers` generated pictures; `game/Board` who blocks whom; `game/Solver` beam search; `bot/BotEngine` main loop; `bot/Faces` numbers for faces; `bot/Deal` remembers what was where |
| `core/src/test` | `SimGame` = drawn game with a virtual clock; `Level` = rules without pictures; mains: `Frames` (what is read from the video), `Check` (reader against the truth), `Watch` (24 games), `Sweep`, `Tune` (solver weights), `MakeFaces` (writes `Flowers.kt`), `MakeWeb` (writes `tools/pictures.js`); `resources/frames/f*` frames of the video |
| `app/` | `service/` (accessibility, overlay), `MainActivity`, `update/AppUpdater`, `Images` (debug drawing, reports) |

## Game rules

Seen in the video (level 2, one layer, lost on purpose):

- A tile can be taken if its left or its right side is free; the others are drawn dark (x 0.525). It flies to the tray (~0.5 s), two
  equal ones vanish ~0.5 s later. Four different ones in the tray = lost.
- Lost: "Continue" (green, plays an ad) / "No, thanks" (red), then "Home" (red) / "Restart" (green).

Assumed, never seen: levels with several layers and how they are drawn, that the same level is dealt the same way again, that all
flowers match each other (the two in level 2 are there once each), what shuffle does, the screen after a won level.

## Don't break

- Never tap "Continue" or the ad. `BotEngine.dialogButton` checks colors, order, sizes and distances. The shuffle button is only
  used while it shows "2" (the only number ever seen; 0 may play an ad), once per game, and only if nothing can be taken any more:
  "not solved" mostly means that tiles are hidden.
- Equal faces differ by up to 0.056, different ones by 0.097 or more (`Faces.LIMIT`). Check with `Frames` after changes to `Face`.
- Tiles that fly look like new tiles and hide the tray's border. New tiles count only if they are at the same place twice.
- What is printed may touch the edge of a tile (nine canes), so `FRAME_MIN` is low; `Check` shows what that costs.
- Tapped tiles are checked after every batch; a batch must not be able to fill the tray even if some of its taps are lost.
- Leftover single types are paired (`Faces.groups`) only if nothing can be hidden.
- The APK is the debug build with `isDebuggable = false`: debuggable apps think several times slower.
- `takeScreenshot` allows one picture per 333 ms. Overlay windows that let touches through must stay at alpha <= 0.8.

## Release (after every finished change, without asking)

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run the tests, build the APK. It must be signed with this machine's debug keystore (`~/.android/debug.keystore`),
   otherwise phones can't update.
3. Commit, push `main`, `gh release create vX.Y.Z mahjongbot-X.Y.Z.apk` with VI/EN notes. The app checks
   `releases/latest` whenever it comes to the front.
