<p align="center">
  <img src="images/icon.png" width="96" alt="">
</p>

<h1 align="center">Mataoto (また音)</h1>

<p align="center">
  A music player worth looking at. Turns an old phone into a dedicated player.<br>
  眺めて楽しい音楽プレイヤー。古いスマホを音楽専用機に。
</p>

<p align="center">
  <strong>Free · No ads · No network access · Android 5.0–17 · 2.6 MB · Beta · Works without Google Play services · GPL-3.0-or-later</strong>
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

### Common questions

#### Mataoto or Mataoto Lite: which one should I install?

Mataoto on Android 5.0–17. Choose Lite on Android 2.1–4.4, or on phones up to Android 14 if you want it lighter.

#### Can it replace the home screen?

Yes. Turn on "music home" in Settings, then choose it as the home app.

#### Does it work without an internet connection?

Yes, always. It plays the music files on your phone, and it has no `INTERNET` permission.

#### Does it work on a phone without Google Play services?

Yes. Mataoto is an APK file you install yourself, and it does not use Google Play, Google Play services or a Google account.

#### Do headphone and Bluetooth buttons work?

Yes. Checked on real phones in December 2026: play and pause with wired headphones on a Sony Xperia Z5 Compact (Android 7.0), and play, pause and next track with wireless earphones on a Pixel 6 (Android 17).

### Download

Get the APK from [Releases](https://github.com/drawerdev/mataoto/releases/latest) and follow the [steps on the website](https://mataoto.netlify.app/en/#install). Made for Android 5.0–17; tested on real phones from Android 5.1 to 17. On Android 7.0 and earlier, GitHub may show a certificate warning, so use https://mataoto.netlify.app/ instead. Releases and that website are the only official sources.

### Designed for

Runs on Android 5.0, 5.1, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16 and 17. One APK.

| | |
|---|---|
| minSdk | 21 (Android 5.0) |
| targetSdk | 36 (Android 16) |

### Permissions

The app has no `INTERNET` permission, so it cannot go online.

| Permission | Why |
|---|---|
| `android.permission.READ_EXTERNAL_STORAGE` | Android 12L and older only (`maxSdkVersion` 32): reading the music files on the phone. |
| `android.permission.WRITE_EXTERNAL_STORAGE` | Android 5.x only (`maxSdkVersion` 22): the system makes missing album-art thumbnails on the spot, and Android 5.x asks the caller for write access. Without it the art does not show. |
| `android.permission.READ_MEDIA_AUDIO` | Android 13 and later: reading the music files on the phone. |
| `android.permission.POST_NOTIFICATIONS` | Android 13 and later: showing the playback notification. |
| `android.permission.FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keeping music playing in the background (the playback service). |
| `android.permission.MODIFY_AUDIO_SETTINGS` | The equalizer (audio effects). |
| `android.permission.ACCESS_NOTIFICATION_POLICY` | Quiet mode: muting the ringtone changes the ringer mode, which needs access to the notification policy. |
| `android.permission.ACCESS_NETWORK_STATE` | Added by the playback library (Media3). It only checks whether there is a connection; the app still cannot go online. |

### Is it safe?

- **The source is here.** You can read it and build it yourself.
- **No INTERNET permission:** Android does not let the app go online. See `app/src/main/AndroidManifest.xml`.
- **No ads, analytics or accounts.**

| | SHA-256 |
|---|---|
| APK (1.0.0-beta.3) | `d260e331348977233007edfbd6a875f0e6a5a396181b22d3b1a63fafb2ac495c` |
| Signing certificate (same for every version) | `75c9bbd7733633dfb4e1f49ad822455416d1af53c8550d6bfe03525d5ac3848e` |

Builds you make yourself are signed with your own key, so they can't be installed over the official APK.

### Tested by the author

I design the app and test every release on my own old phones.

| Device | Android | How | What was checked | Date |
|---|---|---|---|---|
| Vodafone VFD 200 (320×480) | 5.1 | real phone | New install of beta.2. The rows on the "about" screen fit on the screen in Japanese and English. | 2026-11 |
| Sony Xperia Z5 Compact (SO-02H) | 7.0 | real phone | beta.3 over beta.2: starts, music permission and the default home kept, page swipes. | 2026-12 |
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

There are only a few automated tests so far.

### Report a problem

Reports are welcome: [Issues](https://github.com/drawerdev/mataoto/issues) or the [form](https://docs.google.com/forms/d/e/1FAIpQLSf_zoyWq96qTkPaVP3LHtkUCGloQqXUa2P9kBcE_pbT9mfy3Q/viewform). This is a one-person project, so replies usually come on weekends, and I may be slow with pull requests.

Found a security problem? Please do not open a public issue. See [SECURITY.md](.github/SECURITY.md).

### License

GPL-3.0-or-later (GNU General Public License v3.0 or later). See `LICENSE`. If you distribute a modified version, please do not use the Mataoto name or icon, so people can tell it apart from the official app. Bundled font: Open Sans (SIL Open Font License 1.1). Libraries: AndroidX, Jetpack Compose, Media3, Kotlin, Coil (Apache License 2.0). See `NOTICE`.

AI is used in development.

### Other apps by drawerdev

- [Mataoto Lite](https://github.com/drawerdev/mataotolite) — The light edition of Mataoto: a music player and home screen. (Android 2.1–14)
- [Kurakagi](https://github.com/drawerdev/kurakagi) — An offline two-factor authenticator (TOTP) for old and new Android phones. (Android 2.1–17)
- [HauntChat](https://github.com/drawerdev/hauntchat) — AI chat for old and new Android phones. Start free, or bring your own key. (Android 2.3–17, BlackBerry 10)
- [PocketHop](https://github.com/drawerdev/pockethop) — iPhone, PC, BlackBerry 10, Windows Phone: connect them all to one Android phone. (Android 2.3–17, BlackBerry 10)
- [TrailPocket](https://github.com/drawerdev/trailpocket) — Offline map, search and walking or cycling routes for old and new Android phones. (Android 4.4–17)

See <https://drawerdev.github.io/> for the full list.

### Support

If you like the app, you can support drawerdev on [OFUSE](https://ofuse.me/drawerdev) (optional, changes nothing in the app).

Mataoto's official accounts are listed [on the website](https://mataoto.netlify.app/en/#official).

---

## 日本語

端末に入っている音楽ファイルを再生するプレイヤーです。大きな文字が横に流れるパノラマ画面で、ホーム画面ごと音楽専用にもできます。スリープタイマー、前回の続きから再生、ロック画面の再生画面、quiet mode、headphones only、ピン留め、アクセントカラー、イコライザー。ストリーミング再生、USB DAC への直接出力、DSD はできません。

個人が作っているアプリです。Microsoft、Sony、Google とは関係ありません。

### よくある質問

#### Mataoto と Mataoto Lite、どちらを入れればいいですか？

Android 5.0〜17 は Mataoto です。2.1〜4.4 の端末か、14 までの端末で軽さを優先するなら Lite です。

#### ホーム画面にできますか？

できます。設定の「music home」をオンにして、ホームアプリに選びます。

#### インターネットにつながなくても使えますか？

いつでも使えます。端末の中の曲を再生するアプリで、`INTERNET` の権限がありません。

#### Google Play 開発者サービスが無い端末でも使えますか？

使えます。Mataoto は APK のファイルを自分で入れるアプリで、Google Play も、Google Play 開発者サービスも、Google アカウントも使いません。

#### イヤホンや Bluetooth のボタンは使えますか？

使えます。2026 年 12 月に実機で確かめました。Sony Xperia Z5 Compact（Android 7.0）と有線のイヤホンで再生と一時停止、Pixel 6（Android 17）とワイヤレスイヤホンで再生・一時停止・次の曲です。

### 入手

[Releases](https://github.com/drawerdev/mataoto/releases/latest) から APK を入手して、[Web サイトの手順](https://mataoto.netlify.app/#install)のとおりに入れてください。Android 5.0〜17 向けです。Android 7.0 以下では GitHub で証明書の警告が出ることがあるので、https://mataoto.netlify.app/ を使ってください。公式の入手先は、ここの Releases とこの Web サイトだけです。

### 設計の対象

Android 5.0、5.1、6、7、8、9、10、11、12、13、14、15、16、17 で使えるように作っています（APK は 1 本）。

| | |
|---|---|
| minSdk | 21（Android 5.0） |
| targetSdk | 36（Android 16） |

### 権限

アプリに `INTERNET` の権限はありません。通信はできません。

| 権限 | 使う理由 |
|---|---|
| `android.permission.READ_EXTERNAL_STORAGE` | Android 12L 以前だけ（`maxSdkVersion` 32）。端末の中の音楽ファイルを読むため。 |
| `android.permission.WRITE_EXTERNAL_STORAGE` | Android 5.x だけ（`maxSdkVersion` 22）。まだ作っていないアルバムアートの縮小画像を、システムがその場で作るとき、5.x は呼び出し側に書き込み権限を求めるため。無いとアートが出ません。 |
| `android.permission.READ_MEDIA_AUDIO` | Android 13 以降。端末の中の音楽ファイルを読むため。 |
| `android.permission.POST_NOTIFICATIONS` | Android 13 以降。再生中の通知を出すため。 |
| `android.permission.FOREGROUND_SERVICE`・`FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 裏でも音楽を鳴らし続けるため（再生サービス）。 |
| `android.permission.MODIFY_AUDIO_SETTINGS` | イコライザー（音の効果）のため。 |
| `android.permission.ACCESS_NOTIFICATION_POLICY` | quiet mode のため。着信音を消すと着信モードが変わるので、通知ポリシーへのアクセスが要ります。 |
| `android.permission.ACCESS_NETWORK_STATE` | 再生ライブラリ（Media3）が付ける権限です。つながっているかを見るだけで、通信はできません。 |

### 安全ですか？

- **ソースコードはここにあります。** 読むことも、自分でビルドすることもできます。
- **インターネット権限がありません。** Android の仕組みとして、アプリは通信できません。
- **広告・解析・アカウント登録はありません。** APK と署名証明書の SHA-256 は上の表のとおりです。

自分でビルドした APK は、自分の鍵で署名されます。公式の APK の上からは入れられません。

### 作者が確かめた範囲

設計と確認は作者がして、版を出すたびに、作者の古い端末で確かめています。

| 機種 | Android | 確かめ方 | 何を確かめたか | 日付 |
|---|---|---|---|---|
| Vodafone VFD 200（320×480） | 5.1 | 実機 | beta.2 を新しく入れた。「このアプリについて」の行が、日本語・英語とも画面からはみ出さない | 2026-11 |
| Sony Xperia Z5 Compact（SO-02H） | 7.0 | 実機 | beta.2 の上に beta.3: 起動する。音楽の権限と既定のホームが残る。ページの横送り | 2026-12 |
| Sony Xperia X Compact（SO-02J） | 8.0 | 実機 | beta.1 の上に beta.2: 設定・ピン留め・ホームが残る。「公式サイト」「動作を報告」が開く。ブラウザが無くても落ちない | 2026-11 |
| Pixel 6 | 17 | 実機 | beta.1 の上に beta.2: 設定（アクセントカラー・最後の曲など）が残る。「公式サイト」で配布ページが開き、英語の表示なら英語のページが開く。「動作を報告」でフォームが開き、アプリ名・機種・Android の版・アプリの版が入っている | 2026-11 |

確かめていないもの: Android 5.0 と、エミュレーター。

### 利用者の報告

| 機種 | Android | 結果 | 報告 | 日付 |
|---|---|---|---|---|
| — | — | — | — | — |

お使いの端末で動きましたか？ Issue の「動作の報告」か、<https://drawerdev.github.io/> のフォームで知らせてください。

### ビルド

必要なもの: JDK 21 と Android SDK（compileSdk 36）。

```
./gradlew assembleDebug
```

APK は `app/build/outputs/apk/debug/` にできます。モジュール: `:app`（画面）、`:core:designsystem`（テーマと部品）、`:core:player`（Media3 の再生サービス、MediaStore、設定）。

自動のテストはまだ少しだけです。

### 問題の報告

報告は [Issues](https://github.com/drawerdev/mataoto/issues) か[フォーム](https://docs.google.com/forms/d/e/1FAIpQLSf_zoyWq96qTkPaVP3LHtkUCGloQqXUa2P9kBcE_pbT9mfy3Q/viewform)へ。一人で作っているので、返事は週末が多いです。

セキュリティの問題は、公開の issue に書かず、[SECURITY.md](.github/SECURITY.md) の方法で知らせてください。

### ライセンス

GPL-3.0-or-later（GNU General Public License v3.0 以降。`LICENSE`）。改変した物を配るときは、Mataoto の名前とアイコンを使わないでください（本物と見分けられるようにするため）。同梱フォントは Open Sans（SIL Open Font License 1.1）、ライブラリは Apache License 2.0 です。詳しくは `NOTICE`。

開発に AI を使っています。

### drawerdev のほかのアプリ

- [Mataoto Lite](https://github.com/drawerdev/mataotolite) — Mataoto の軽量版。ホーム画面にもなる音楽プレイヤー。（Android 2.1〜14）
- [Kurakagi](https://github.com/drawerdev/kurakagi) — 通信しない 2 段階認証（TOTP）。古い端末でも、新しい端末でも。（Android 2.1〜17）
- [HauntChat](https://github.com/drawerdev/hauntchat) — 古い端末でも、新しい端末でも使える AI チャット。無料で始められます。自分のキーも使えます。（Android 2.3〜17、BlackBerry 10）
- [PocketHop](https://github.com/drawerdev/pockethop) — iPhone も PC も、BlackBerry 10 も Windows Phone も、Android 1 台につながる。（Android 2.3〜17、BlackBerry 10）
- [TrailPocket](https://github.com/drawerdev/trailpocket) — 通信しない地図。検索と、徒歩・自転車の道案内も。（Android 4.4〜17）

一覧は <https://drawerdev.github.io/> にあります。

### 応援

気に入ったら、[OFUSE](https://ofuse.me/drawerdev) で drawerdev を応援できます（任意。アプリの機能は変わりません）。

Mataoto の公式のアカウントは[サイト](https://mataoto.netlify.app/#official)に載っています。
