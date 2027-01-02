# LTC Video

[<img src="docs/download.svg" alt="Download LTC Video" width="360">](https://github.com/pouiyhgfc/ltc-video/raw/download/LTC-Video.apk)

A simple video player for Android. It shows videos from the folders you choose, not everything on your phone. You start with just Downloads.

## What it does

- **Your folders only.** Tap the folder button (**Choose folders**) to turn folders on or off. Turning a folder on includes what's inside it.
- **Continue watching.** Picks up where you stopped.
- **Swipe and tap.** Swipe sideways to move through the video, up or down on the left for brightness and on the right for volume. Double-tap the left or right side to jump 10 seconds. Press and hold for 2× speed.
- **Subtitles and audio.** Choose a track in the video, or **Choose file** for a separate file such as `.srt`.
- **Speed**, **Fill screen**, **Rotate**, **Lock screen** and **Picture-in-picture**.
- **Trash, not gone.** **Move to trash** uses Android's own trash, and you can undo it right away.

## Install

1. On your phone, tap the **Download** button above, or [this link](https://github.com/pouiyhgfc/ltc-video/raw/download/LTC-Video.apk). Your browser may warn about `.apk` files: choose to download anyway.
2. Open the file. Android asks once whether your browser may install apps: allow it, go back and tap **Install**.
3. Open LTC Video. Tap **Allow access** so it can see your videos.

You need Android 13 or newer and a 64-bit (arm64) phone, which is nearly every phone from recent years. Updates install over the old version and keep your settings.

To open videos from other apps with it: tap a video in, for example, your file manager, choose LTC Video and then **Always**. If another app opens by itself, go to that app's info in Android settings and clear its defaults.

## Good to know

- Android asks you to confirm each time you move something to the trash. To skip that, go to **Choose folders**, scroll down and turn on **Without Android asking**.
- It only plays videos on your phone. No streaming.
- When Android asks for access, choose all videos. With only a few selected, the app shows just those.
- Tested on an emulator. Very large (4K) videos have not been tested on a real phone yet.

## Privacy

The app has no internet permission, so it can't send anything. No account, no ads, no tracking. If you have Android's own backup turned on, that backup also holds what this app remembers, such as your settings, what you opened and where you stopped.

## Build it yourself

You need JDK 21 and the Android SDK (platform 37).

```
./gradlew testDebugUnitTest :app:assembleRelease
```

The app ends up in `app/build/outputs/apk/release/`. Without the signing key you get a test version, signed with Android's own debug key. Android won't install that over the version from the Download button: remove that one first, which also removes its settings.

Notes on how it's built (in Dutch): [docs/techniek.md](docs/techniek.md).

## Credits and licence

- [AndroidX Media3](https://github.com/androidx/media), Apache 2.0
- [nextlib](https://github.com/anilbeesetti/nextlib) with FFmpeg, GPL 3.0: plays sound and video your phone can't play by itself
- [Jetpack Compose and AndroidX](https://developer.android.com/jetpack/androidx), Apache 2.0
- [Figtree](https://github.com/erikdkennedy/figtree) typeface, SIL Open Font License 1.1 ([text](deel/src/main/assets/OFL-Figtree.txt))

This app is free software under the [GNU GPL 3.0](LICENSE). You may use, change and share it, as long as you share the source code under the same licence.
