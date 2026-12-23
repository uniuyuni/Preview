# Preview

Androidのカメラプレビューアプリです。Camera2 APIを使用して背面カメラの映像をフルスクリーンでリアルタイム表示します。

![Preview](Preview.png)

## 概要

- カメラの映像をリアルタイムにプレビュー表示
- ノッチ対応のフルスクリーン表示
- アスペクト比を自動補正(画面を覆うように中央で切り抜き、画面の回転にも追従)
- カメラが使えないときは理由をトースト表示
- スリープ防止（画面を常時点灯）

## 動作環境

| 項目 | 内容 |
|------|------|
| 最小SDKバージョン | 23 (Android 6.0 Marshmallow) |
| ターゲットSDKバージョン | 36 (Android 16) |
| 言語 | Java |
| ビルドツール | Gradle 9.4.1 / Android Gradle Plugin 9.2.1 |

## セットアップ

1. リポジトリをクローン
2. Android Studio で開く
3. Gradle Sync を実行
4. デバイスまたはエミュレーターで実行

## 必要な権限

- `android.permission.CAMERA` — カメラ映像へのアクセス

起動時にカメラ権限を求めるダイアログが表示されます。拒否した場合は理由を表示してアプリが終了します。

## アーキテクチャ

Camera2 API のコールバックチェーンで構成されています。

```
MainActivity
  └─ openCamera()
       └─ OpenCameraCallback (CameraDevice.StateCallback)
            └─ CameraCaptureSessionCallback (CameraCaptureSession.StateCallback)
```

| クラス | 役割 |
|--------|------|
| `MainActivity` | パーミッション取得・TextureView の初期化・ライフサイクル管理 |
| `OpenCameraCallback` | カメラデバイスのオープン/クローズ処理・キャプチャセッションの開始 |
| `CameraCaptureSessionCallback` | プレビューのリピートリクエスト管理 |
| `PreviewMath` | プレビューサイズの選択と表示変換の計算(単体テストあり) |
| `CameraErrorListener` | カメラの失敗をログとトーストで知らせる窓口 |

## ビルド方法

システムに JDK が無ければ Android Studio 同梱の JDK を使います(`build_app.sh` は自動で使います)。

```bash
# 単体テストを流してリリース版 APK を作り dist/Preview-<版>.apk に置く
./build_app.sh

# つないだ端末にも入れる
./build_app.sh --install

# 個別に実行する場合
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

### リリース署名

署名の鍵とパスワードはリポジトリに置きません。`~/.gradle/gradle.properties` に次を書くとその鍵で署名し、無ければデバッグ鍵で署名します(デバッグ鍵の APK は端末で試す用で、Play には出せません)。

```properties
previewStoreFile=/path/to/upload.jks
previewStorePassword=...
previewKeyAlias=key0
previewKeyPassword=...
```

## プライバシーポリシー

[PrivacyPolicy.html](PrivacyPolicy.html) を参照してください。
