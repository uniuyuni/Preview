# Preview — STATUS

## 概要
- Android(Java / Camera2)の背面カメラ全画面プレビューアプリ。Play 公開版あり(applicationId `com.uniuyuni.preview`)。
- 現在の版: **1.1**(versionCode 2)。minSdk 23 / targetSdk 36 / compileSdk 36.1。
- ビルド: Gradle 9.4.1 / AGP 9.2.1。JDK はシステムに無いので Android Studio 同梱(JDK 25)を使う。`./build_app.sh` で単体テスト+リリース APK(`dist/Preview-<版>.apk`)。
- origin: github.com/uniuyuni/Preview(**公開**)。

## 共通の決定
- リリース署名の鍵とパスワードはリポジトリに置かない。`~/.gradle/gradle.properties` の `previewStoreFile` / `previewStorePassword` / `previewKeyAlias` / `previewKeyPassword` から読み、無ければデバッグ鍵で署名する。
- `*.pepk` `*.jks` `*.keystore` `/dist` `/build` は .gitignore 済み。

## 2026-12-23 点検・修正・整理
### 点検(PR review toolkit: code-reviewer / silent-failure-hunter)
pr-test-analyzer はテストが雛形だけだったので使っていない。指摘 10 件をすべて修正(ユーザー指示「全部直す」)。
1. 署名パスワードが app/build.gradle に平文で公開 → 外部のプロパティから読むよう変更。履歴からも削除(下記)。
2. `private_key.pepk` が公開履歴にあり .gitignore にも無い → .gitignore 追加、履歴から削除。
3. Gradle 7.4 / AGP 7.3.1 は JDK 17 までしか動かず、ビルド不可。targetSdk 32 → Gradle 9.4.1 / AGP 9.2.1、targetSdk 36 へ。
4. 前面カメラで判定していた・`finish()` 後に return が無い・背面カメラ無しで NPE・最後の背面カメラを選ぶ・出力サイズの null 未確認 → 修正。
5. 縦横比補正が `(pw/ph)²` で画面サイズ無視、左端基準、`setDefaultBufferSize` 未設定 → `PreviewMath` で 1080p 以下・センサーと同じ縦横比(1% 許容)のサイズを選び、中央基準で画面を覆う変換に。
6. 回転で横倒し → 画面の回転を打ち消す変換を入れ、Activity が作り直されない 180° 回転も DisplayListener で追従(縦固定は採らなかった。targetSdk 36 では大画面端末で向き固定が無視されるため)。
7. onPause と onOpened の競合でカメラを掴みっぱなし・リスナからの二重オープン・Surface 未解放 → closed フラグ、`openCameraIfReady()` に条件を集約、`Surface.release()`。
8. 失敗の黙殺 → `CameraErrorListener` 経由で `Log.e` とトースト(英語/日本語)。権限拒否時も理由を出して終了。
9. 計装テストのパッケージが `com.example.preview` → 修正。2+2 の雛形単体テストは削除し、`PreviewMathTest`(9 件)を追加。
10. STATUS.md が無い → 本ファイル。
- 追加で lint エラー 4 件(cutout 属性の API 27、app_name の翻訳、uses-feature 無し)を修正。uses-feature camera は required=true(CAMERA 権限で暗黙に required=true だったので Play の配信対象は変わらない)。
- ponytail-review: 縦横比の一致判定が厳密すぎる 1 件 → 1% 許容に修正済み。

### 確認
- `./gradlew testDebugUnitTest lintDebug assembleDebug` 成功、単体テスト 9/9、lint エラー 0(警告は依存の新版通知など)。
- `./build_app.sh` 成功、`dist/Preview-1.1.apk`(デバッグ鍵署名、min 23 / target 36)。
- **未確認**: 実機・エミュレータでの動作(接続端末なし)。特に変換の前提「TextureView は自然な向きに回した映像をビュー全体へ引き伸ばす」(Camera2Basic と同じ前提)は実機で縦・横・逆さを見て確かめる必要がある。計装テストも未実行。

### 履歴の書き換え(ユーザー指示)
- `git filter-branch` で全コミットから `private_key.pepk` を除き、app/build.gradle のパスワードを伏せ字にして origin/main へ force push。
- 注意: GitHub 上では古いコミットが SHA 指定でしばらく見える可能性があり、既にクローンした人の手元にも残る。パスワードは漏れたものとして扱うこと。

### 整理(ユーザー承認分のみ)
- `~/.Trash/Preview_cleanup_20261223/` へ移動: `app/build`(81.2 MB 以上)、`app/debug`(2023 年のデバッグ aab、4.2 MB)、`.gradle`(3.4 MB)、`build`(136 KB)、`.idea`(40 KB)、空ディレクトリ `app/src/androidTest/java/com/example`。ゴミ箱を空にすると約 89 MB 以上空く(clone-du 測定)。
- 配布方針の決定後に追加で移動: `app/release`(旧 Play 版 1.0 の署名済み aab/apk、7.8 MB。署名者 CN=uniuyuni、証明書 SHA-256 `ad5659084d3476d900bf99754da2669c15587a315fb46482fb5f63c6e19de5e2`)、`private_key.pepk`。合計で空にすると約 97 MB 以上空く。
- 残したもの: `dist/`(新しい APK)。

## 未解決・次の作業
- 配布方針(2026-12-23 ユーザー決定): Google Play の開発者アカウントは閉鎖済み。Play には出さず、APK を端末へ直接入れる。
  - 旧アップロード鍵(所在不明)は不要になった。Play App Signing のリセット案・新規アプリとして出し直す案は不採用。
  - 上書き更新を続けるには署名鍵を固定する必要がある(デバッグ鍵は Mac ごとに違う)。自分用のリリース鍵を作り `~/.gradle/gradle.properties` に `previewStoreFile` などを設定する。鍵ファイルはリポジトリの外に置き、バックアップする。
  - 未設定の間はデバッグ鍵で署名される。旧 Play 版(CN=uniuyuni)が入っている端末では署名が違うので、一度アンインストールしてから入れる。
- 実機で縦・横・逆さ・アプリ切り替え・権限拒否を確認する。
