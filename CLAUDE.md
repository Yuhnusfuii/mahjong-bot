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

`tools/fake-game.html` is the game as a web page (`#0` level 2 of the video, `#1` three layers, `#3` piles like in level 13). To try the installed app: serve
`tools/`, `adb reverse` the port, open it in Chrome on an emulator, tap an empty place (full screen), press Auto. Start the
emulator with `-no-snapshot -gpu swiftshader_indirect`; loading its snapshot crashes it.

The real game (`gg.dolly.mahjongmania`) is installed in the user's MuMu Player (Android 15, 900 x 1600): `adb connect 127.0.0.1:16384`, install the
APK, set `enabled_accessibility_services` again after every install, start the floating panel, tap Auto, follow `logcat -s MahjongBot`.
Never tap ads. MuMu's graphics froze once while an ad was shown (`screencap` hangs); only a restart of MuMu helps.

## Map

| Path | Role |
|---|---|
| `core/` (plain JVM) | `vision/ScreenReader` screenshot → tiles, covered fragments, tray, dialog buttons; `vision/Face` compares what is printed on tiles; `vision/Shuffle` the shuffle button; `vision/Flowers` generated pictures; `game/Board` who blocks whom; `game/Heights` how high the piles are, from what is bright; `game/Solver` beam search; `bot/BotEngine` main loop; `bot/Faces` numbers for faces; `bot/Deal` remembers the piles |
| `core/src/test` | `SimGame` = drawn game with a virtual clock; `Level` = rules without pictures; mains: `Frames` (what is read from the videos, distances of faces), `Check` (reader against the truth), `Watch` (24 games), `Sweep`, `Tune` (solver weights), `MakeFaces` (writes `Flowers.kt`), `MakeWeb` (writes `tools/pictures.js`); `resources/frames/f*` frames of the video of level 2, `h*` of level 13 (labelled in `Frames.level13`), `m*` levels between 1 and about 13 and dialogs (numbers in the names are guesses) on MuMu Player |
| `app/` | `service/` (accessibility, overlay), `MainActivity`, `update/AppUpdater`, `Images` (debug drawing, reports) |

## Game rules

Seen in the video (level 2, one layer, lost on purpose):

- A tile can be taken if its left or its right side is free; the others are drawn dark (x 0.525). It flies to the tray (~0.5 s), two
  equal ones vanish ~0.5 s later. Four different ones in the tray = lost.
- Lost: "Continue" (green, plays an ad) / "No, thanks" (red), then "Home" (red) / "Restart" (green).

Seen in the video of level 13 (played by version 1.0.0, which lost):

- Tiles lie **exactly** on top of others; the perspective shifts them by only ~3 px per layer, away from the middle of the screen.
  Nothing of the lower tile can be seen, but a bright tile with neighbours on both sides must be higher than one of them.
- The rim of a higher tile covers some pixels of the left/upper edge of dark neighbours (`ScreenReader.beside`).
- Flowers (mum, bamboo, orchid, plum) and seasons (spring, summer) are there once each, so they surely match within their group.
- The shuffle button counts down (3, 2, 1 seen) and leaves the tray as it is; Restart fills it up. Left of it is "undo", unused so far.
- The user's phone has a round floating button that lies on the second slot of the tray.

Seen in the real game on MuMu (from level 1 to about 13, version 1.1.0 and later):

- **The tray refuses tiles while 4 are in it, and a pair that is vanishing still counts** (~1 s after its second tap). The tapped tile is
  lifted and put back; 1.1.0 thought it was gone and lost. `SimGame` does the same (`refused`).
- The same level is dealt the same way again. Mum and bamboo match; autumn and winter exist.
- The size of the tiles depends on the level, the size of the tray on the screen. Big tiles are as high as the inside of the tray,
  overlap each other in it and cut through its rim. Slots keep their places when a pair vanishes, there are gaps.
- The first row may lie half below the tray (`ScreenReader.under`, `Face.from`).
- Won: "Home" (red) / "Continue" (green) at the place of "Home" / "Restart". It leads to the next level. Interstitial ads close themselves or
  wait for the user; the bot just waits.

Assumed, never seen: layers shifted by half a tile, the shuffle button at 0.

## Don't break

- Never tap the "Continue" of a lost game (alone or above "No, thanks") or an ad. `BotEngine.dialogButton` checks colors, order, sizes and distances. The shuffle button is only
  used while it shows "1", "2" or "3" (0 may play an ad), and only if nothing can be taken any more: "not solved" mostly means that
  tiles are hidden.
- Cat and wolf differ by only ~0.10; the nearest equal face is mostly closer than 0.07 (`Faces.LIMIT` 0.092). More blur in `Face`
  makes them equal: 1.0.0 lost because of that. Check with `Frames` after changes; `Flowers.kt` must be made again then.
- A slot of the tray is empty if it is dark, not "if it isn't white". What the bot has put into the tray (`BotEngine.memory`)
  counts more than the pictures of the slots.
- After a tap, another tile at the same place means that it has worked and that something came to light.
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
