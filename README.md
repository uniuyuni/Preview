# Preview

Androidのカメラプレビューアプリです。Camera2 APIを使用して背面カメラの映像をフルスクリーンでリアルタイム表示します。

![Preview](Preview.png)

## 概要

- カメラの映像をリアルタイムにプレビュー表示
- ノッチ対応のフルスクリーン表示
- アスペクト比を自動補正
- スリープ防止（画面を常時点灯）

## 動作環境

| 項目 | 内容 |
|------|------|
| 最小SDKバージョン | 23 (Android 6.0 Marshmallow) |
| ターゲットSDKバージョン | 32 (Android 12L) |
| 言語 | Java |
| ビルドツール | Gradle |

## セットアップ

1. リポジトリをクローン
2. Android Studio で開く
3. Gradle Sync を実行
4. デバイスまたはエミュレーターで実行

## 必要な権限

- `android.permission.CAMERA` — カメラ映像へのアクセス

起動時にカメラ権限を求めるダイアログが表示されます。拒否した場合はアプリが終了します。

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

## ビルド方法

```bash
# デバッグビルド
./gradlew assembleDebug

# リリースビルド
./gradlew assembleRelease
```

## プライバシーポリシー

[PrivacyPolicy.html](PrivacyPolicy.html) を参照してください。
