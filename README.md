# FreshKey

<p align="center">
  <img src="images/banner.webp" alt="FreshKey" width="420">
</p>

A light on-screen keyboard for Android TV that you drive with the remote's D-pad.
No ads, no tracking, and no permissions at all (not even Internet).

<p align="center">
  <img src="images/keyboard.webp" alt="Keyboard on a TV screen" width="640">
</p>

## Features

Added for TV:

- Navigate the keys with the D-pad and press OK to type, with a clear focus highlight on the active key
- The long-press alternatives popup (accents, symbols) also works with the D-pad
- Left/right cursor keys in the bottom row
- Saved texts and clipboard history, one press away ([details](#saved-texts-and-clipboard-history))
- Copy and Paste keys in place of the comma and period keys, with long-press Copy for the whole text ([details](#copy-and-paste-keys))
- Centered compact keyboard, or a floating card with a gap from the bottom edge
- Optional "Minimal TV style" (in Appearance): keys without frames on a panel as wide as the screen, the focus as a circle, common punctuation next to the letters and the confirm key on the right. It works with every language and every theme
- Adjustable keyboard width, height and distance from the bottom edge. The defaults give a compact TV look out of the box: centered, 80% wide, 70% high, with the number row on. Sizes are relative to the screen, so it looks about the same on every TV. The "Modern TV style" switch in Appearance turns this look on or off in one press, whatever theme you use. Switching it off brings back your previous settings
- Shows up in the TV launcher (Leanback) with its own icon and banner
- Settings screen designed for TV: dark two-pane layout, large text, clear D-pad focus, safe-area margins
- Six themes. FreshKey Dark (the default) and FreshKey Light, a translucent version of each that shows what is behind the keyboard (FreshKey Glass and FreshKey Light Glass), and FreshKey Aurora, with dark letters on bright glass keys over a soft picture, also as the translucent FreshKey Aurora Glass. There is no blur, so they are drawn as fast as the others. The background of the settings follows the theme
- "Key frames" (in Appearance): every key is a box, or, switched off, a flat design with the letters right on the panel. Works in every theme

Also included:

- Small size: the release APK is under 1 MB
- Number row and long-press alternatives
- 48 layout definitions and many translations, including Turkish

Not included, and not planned: emoji, GIFs, spell checking, swipe typing, voice input.

<p align="center">
  <img src="images/settings.webp" alt="Settings screen" width="640">
</p>

<p align="center">
  <img src="images/keyboard-light.webp" alt="Keyboard with the FreshKey Light theme" width="420">
  <img src="images/settings-light.webp" alt="Settings screen with the FreshKey Light theme" width="420">
</p>

<p align="center">
  <img src="images/keyboard-minimal.webp" alt="Keyboard in the minimal TV style" width="420">
  <img src="images/keyboard-minimal-light.webp" alt="Keyboard in the minimal TV style with the FreshKey Light theme" width="420">
</p>

<p align="center">
  <img src="images/keyboard-glass.webp" alt="Keyboard with the FreshKey Glass theme" width="420">
  <img src="images/keyboard-glass-flat.webp" alt="Keyboard with the FreshKey Glass theme, without key frames" width="420">
</p>

<p align="center">
  <img src="images/keyboard-light-glass.webp" alt="Keyboard with the FreshKey Light Glass theme" width="420">
  <img src="images/keyboard-light-glass-flat.webp" alt="Keyboard with the FreshKey Light Glass theme, without key frames" width="420">
</p>

<p align="center">
  <img src="images/keyboard-aurora.webp" alt="Keyboard with the FreshKey Aurora theme" width="420">
  <img src="images/keyboard-aurora-flat.webp" alt="Keyboard with the FreshKey Aurora theme, without key frames" width="420">
</p>

<p align="center">
  <img src="images/keyboard-aurora-glass.webp" alt="Keyboard with the FreshKey Aurora Glass theme" width="420">
  <img src="images/settings-aurora.webp" alt="Settings screen with the FreshKey Aurora theme" width="420">
</p>

## Copy and Paste keys

Selecting and copying text with a D-pad remote is normally slow and cumbersome. The bottom row has dedicated
Copy (left of the spacebar) and Paste (right of the cursor arrow keys) keys:

- **Copy, single press:** selects (highlights) and copies the first word in the text field.
- **Copy, long press:** selects (highlights) and copies the entire text in the text field.
- **Paste, single press:** inserts the text from the clipboard into the active text field.
- **Paste, long press:** opens a small popup with `/ . , - _ :`, so you can type URLs without leaving the main layout.
- In the minimal TV style, Copy is right of the spacebar and Paste is at the end of the last row of letters.

Smart selection handling, while text is highlighted by the Copy key:

- Typing a character, pressing Space or pressing Paste moves the cursor to the end of the text instead of
  overwriting the highlighted text.
- Backspace deletes the highlighted text.
- The left and right arrow keys collapse the highlight to its start or end, so you can move the cursor freely.

The comma and period keys are still available on the ?123 symbols layout, and in the Paste long-press popup.

## Saved texts and clipboard history

<p align="center">
  <img src="images/keyboard-texts.webp" alt="The list with the saved texts and the clipboard history" width="640">
</p>

The bookmark key (left of the spacebar) or the blue button of the remote opens a list in the place of the keys:
the texts you saved on the left, the last 10 copied texts on the right.

- **OK:** types the text. A text that does not fit in its row is shown in full at the bottom.
- **Long press on OK:** saves a copied text, moves a saved text to the top, or deletes it.
- **Save what is typed:** saves the content of the text field. It is not offered in password fields.
- **Add or edit:** opens "Saved texts and clipboard" in the settings, where you can add, change and delete texts.
- **Clear history:** press it twice.
- **Back** or the blue button closes the list.

The same settings screen hides the bookmark key (the blue button keeps working) and switches the clipboard history
off, which also deletes it. Both lists stay on the device: see [PRIVACY.md](PRIVACY.md).

## Compared with Gboard on TV

Measured with adb (`dumpsys meminfo`, `ps`, `top`). FreshKey: release build on a TV with Android 11. Gboard:
earlier measurements from the original project. Numbers differ by device, Android version and Gboard version.

| Metric | Gboard TV | FreshKey |
| --- | --- | --- |
| APK size | 24.1 MB | 0.83 MB |
| RAM, idle in background (total PSS) | ~62.8 MB | ~10 MB until the keyboard is first opened, then ~22-33 MB |
| RAM, keyboard open (total PSS) | ~63-68 MB | ~22-24 MB, up to ~37 MB with its own settings screen open behind it |
| Threads, idle | 59-60 | 16 |
| CPU, idle | 0-1% | 0% |
| Permissions / network | Internet and microphone | None, fully offline |

Gboard does a lot more (word prediction, dictionaries, voice, emoji, GIFs, cloud features), so this compares
size and resource use, not features. FreshKey only types text.

Gboard is a trademark of Google LLC. FreshKey is not affiliated with Google.

## Install

Download `app-release.apk` from the [latest release](../../releases/latest), or [build it yourself](#build). Then,
with network debugging enabled on the TV:

```
adb connect <tv-ip>:5555
adb install -r app-release.apk
adb shell ime enable com.deferino.freshkey/.ime.FreshKeyService
adb shell ime set com.deferino.freshkey/.ime.FreshKeyService
```

Without adb you can enable it in the TV's settings under Device Preferences > Keyboard.
The exact menu name depends on the TV maker.

Versions 1.0.9 and older in this repository are the earlier keyboard that FreshKey grew out of. FreshKey has a new
application ID, so it does not update that app: it is installed next to it, with its own settings. Uninstall the
older keyboard when you no longer need it.

## Build

You need a JDK (17 or newer) and the Android SDK. Then:

```
./gradlew assembleRelease
```

The APK ends up in `app/build/outputs/apk/release/`. A release build is signed with the debug key,
which is fine for sideloading on your own TV. To sign with your own key, run `scripts/create-signing-key.ps1`,
or create `keystore.properties` in the project root yourself (it is git-ignored):

```
storeFile=/path/to/my.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Android installs an update only if it is signed with the same key as the installed app.

### Windows helper scripts

`scripts/` has batch files that build and install in one step. Copy `scripts/tv.example.txt` to
`scripts/tv.txt`, put your TV's `ip:port` in it, then run `scripts\build.bat` and `scripts\install.bat`.
`install.bat` also enables the keyboard and compiles it ahead of time for a faster first start.

## Notes

- Application ID, namespace and Java package: `com.deferino.freshkey`.
- Privacy: see [PRIVACY.md](PRIVACY.md). The policy and the licenses can be read in the settings of the app too.

## Licence

Licensed under the [Apache License 2.0](LICENSE). FreshKey is a modified version of open source work by
others: the origin of the project, the copyright holders and the font licence are listed in [NOTICE](NOTICE).
