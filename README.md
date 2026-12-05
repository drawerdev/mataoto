<p align="center">
  <img src="images/icon.png" width="96" alt="">
</p>

<h1 align="center">Mataoto (また音)</h1>

<p align="center">
  Turn an old Android phone into a music player worth looking at.<br>
  古い Android を、眺めて楽しい音楽専用機に。
</p>

<p align="center">
  <strong>Free · No ads · No network access · Android 5.0+ · 2.6 MB · Beta · GPL-3.0-or-later</strong>
</p>

<p align="center">
  <a href="https://github.com/drawerdev/mataoto/releases/latest"><strong>Download APK</strong></a>
  &nbsp;·&nbsp;
  <a href="https://mataoto.netlify.app/en/"><strong>Website</strong></a>
  &nbsp;·&nbsp;
  <a href="#日本語"><strong>日本語</strong></a>
</p>

<p align="center">
  <img src="images/01-start-en.jpg" width="23%" alt="start page">
  <img src="images/03-albums-en.jpg" width="23%" alt="albums">
  <img src="images/04-artists-en.jpg" width="23%" alt="artists">
  <img src="images/05-player-en.jpg" width="23%" alt="now playing">
</p>

<p align="center">
  <sub>The songs, artists and covers shown are fictional and made for this demo. The covers were made with AI.</sub>
</p>

---

## English

Plays the music files already on your phone. Big type slides sideways across panorama pages, in a look similar to Windows Phone, and it can replace the home screen. Sleep timer, resume, lock screen player, quiet mode, headphones only, pins, accent colors, equalizer. No streaming, bit-perfect USB DAC output or DSD.

Mataoto is an independent app. It is not affiliated with Microsoft, Sony or Google.

### Is it safe?

- **The source is here.** You can read it and build it yourself.
- **No INTERNET permission:** Android does not let the app go online. See `app/src/main/AndroidManifest.xml`, or [the report](https://www.virustotal.com/gui/file/42e65416a250f9235b0146b612fba67bb595d0c38dbdbb87c558610ff9eef001), DETAILS → Permissions.
- **No ads, analytics or accounts.**

| | SHA-256 |
|---|---|
| APK (1.0.0-beta.2) | `42e65416a250f9235b0146b612fba67bb595d0c38dbdbb87c558610ff9eef001` |
| Signing certificate (same for every version) | `75c9bbd7733633dfb4e1f49ad822455416d1af53c8550d6bfe03525d5ac3848e` |

Builds you make yourself are signed with your own key, so they can't be installed over the official APK.

### Install

Get the APK from [Releases](https://github.com/drawerdev/mataoto/releases/latest) and follow the [steps on the website](https://mataoto.netlify.app/en/#install). Android 5.0 or later; tested on real phones from Android 5.1 to 17. On Android 7.0 and earlier, GitHub may show a certificate warning, so use https://mataoto.netlify.app/ instead. Releases and that website are the only official sources.

### Designed for

| | |
|---|---|
| minSdk | 21 (Android 5.0) |
| targetSdk | 36 (Android 16) |

### Tested by the author

| Device | Android | How | What was checked | Date |
|---|---|---|---|---|
| Vodafone VFD 200 (320×480) | 5.1 | real phone | New install of beta.2. The rows on the "about" screen fit on the screen in Japanese and English. | 2026-11 |
| Sony Xperia Z5 Compact (SO-02H) | 7.0 | real phone | beta.2 over beta.1: settings, pins and the default home kept. "website" and "report" in Settings open. With no browser installed, it does not crash and shows a message. | 2026-11 |
| Sony Xperia X Compact (SO-02J) | 8.0 | real phone | beta.2 over beta.1: settings, pins and the home kept. "website" and "report" in Settings open. With no browser installed, it does not crash. | 2026-11 |
| Pixel 6 | 17 | real phone | beta.2 over beta.1: settings (accent color, last song and so on) kept. "website" in Settings opens the download page, in English when the app is in English. "report" opens the form with the app name, phone model, Android version and app version filled in. | 2026-11 |

Not checked: Android 5.0, and any emulator.

### Reports from users

| Device | Android | Result | Report | Date |
|---|---|---|---|---|
| — | — | — | — | — |

Does it work on your phone? Tell us with the "Device report" issue form, or the form at <https://drawerdev.github.io/>.

### Build

Needs JDK 21 and the Android SDK (compileSdk 36).

```
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. Modules: `:app` (screens), `:core:designsystem` (theme and components), `:core:player` (Media3 playback service, MediaStore, settings).

### About the code

I use AI in development. I design the app and test every release on my own old phones. There are only a few automated tests so far.

Reports are welcome: [Issues](https://github.com/drawerdev/mataoto/issues) or the [form](https://docs.google.com/forms/d/e/1FAIpQLSf_zoyWq96qTkPaVP3LHtkUCGloQqXUa2P9kBcE_pbT9mfy3Q/viewform). This is a one-person project, so replies usually come on weekends, and I may be slow with pull requests.

### License

GPL-3.0-or-later (GNU General Public License v3.0 or later). See `LICENSE`. If you distribute a modified version, please do not use the Mataoto name or icon, so people can tell it apart from the official app. Bundled font: Open Sans (SIL Open Font License 1.1). Libraries: AndroidX, Jetpack Compose, Media3, Kotlin, Coil (Apache License 2.0). See `NOTICE`.

By drawerdev · [Official accounts](https://mataoto.netlify.app/en/#official) · [Support](https://ofuse.me/drawerdev) (optional, changes nothing in the app).

---

## 日本語

端末に入っている音楽ファイルを再生するプレイヤーです。大きな文字が横に流れるパノラマ画面で、ホーム画面ごと音楽専用にもできます。スリープタイマー、前回の続きから再生、ロック画面の再生画面、quiet mode、headphones only、ピン留め、アクセントカラー、イコライザー。ストリーミング再生、USB DAC への直接出力、DSD はできません。

個人が作っているアプリです。Microsoft、Sony、Google とは関係ありません。

### 安全ですか？

- **ソースコードはここにあります。** 読むことも、自分でビルドすることもできます。
- **インターネット権限がありません。** Android の仕組みとして、アプリは通信できません。
- **広告・解析・アカウント登録はありません。** APK と署名証明書の SHA-256 は上の表のとおりです。

自分でビルドした APK は、自分の鍵で署名されます。公式の APK の上からは入れられません。

### 入れ方

[Releases](https://github.com/drawerdev/mataoto/releases/latest) から APK を入手して、[Web サイトの手順](https://mataoto.netlify.app/#install)のとおりに入れてください。Android 5.0 以上。Android 7.0 以下では GitHub で証明書の警告が出ることがあるので、https://mataoto.netlify.app/ を使ってください。公式の入手先は、ここの Releases とこの Web サイトだけです。

### 設計の対象

| | |
|---|---|
| minSdk | 21（Android 5.0） |
| targetSdk | 36（Android 16） |

### 作者が確かめた範囲

| 機種 | Android | 確かめ方 | 何を確かめたか | 日付 |
|---|---|---|---|---|
| Vodafone VFD 200（320×480） | 5.1 | 実機 | beta.2 を新しく入れた。「このアプリについて」の行が、日本語・英語とも画面からはみ出さない | 2026-11 |
| Sony Xperia Z5 Compact（SO-02H） | 7.0 | 実機 | beta.1 の上に beta.2: 設定・ピン留め・既定のホームが残る。「公式サイト」「動作を報告」が開く。ブラウザが無くても落ちず、案内が出る | 2026-11 |
| Sony Xperia X Compact（SO-02J） | 8.0 | 実機 | beta.1 の上に beta.2: 設定・ピン留め・ホームが残る。「公式サイト」「動作を報告」が開く。ブラウザが無くても落ちない | 2026-11 |
| Pixel 6 | 17 | 実機 | beta.1 の上に beta.2: 設定（アクセントカラー・最後の曲など）が残る。「公式サイト」で配布ページが開き、英語の表示なら英語のページが開く。「動作を報告」でフォームが開き、アプリ名・機種・Android の版・アプリの版が入っている | 2026-11 |

確かめていないもの: Android 5.0 と、エミュレーター。

### 利用者の報告

| 機種 | Android | 結果 | 報告 | 日付 |
|---|---|---|---|---|
| — | — | — | — | — |

お使いの端末で動きましたか？ Issue の「動作の報告」か、<https://drawerdev.github.io/> のフォームで知らせてください。

### コードについて

開発に AI を使っています。設計と確認は作者がして、版を出すたびに、作者の古い端末で確かめています。自動のテストはまだ少しだけです。

報告は [Issues](https://github.com/drawerdev/mataoto/issues) か[フォーム](https://docs.google.com/forms/d/e/1FAIpQLSf_zoyWq96qTkPaVP3LHtkUCGloQqXUa2P9kBcE_pbT9mfy3Q/viewform)へ。一人で作っているので、返事は週末が多いです。

### ライセンス

GPL-3.0-or-later（GNU General Public License v3.0 以降。`LICENSE`）。改変した物を配るときは、Mataoto の名前とアイコンを使わないでください（本物と見分けられるようにするため）。同梱フォントは Open Sans（SIL Open Font License 1.1）、ライブラリは Apache License 2.0 です。詳しくは `NOTICE`。

作者: drawerdev ・ [公式のアカウント](https://mataoto.netlify.app/#official) ・ [応援](https://ofuse.me/drawerdev)（任意。アプリの機能は変わりません）
