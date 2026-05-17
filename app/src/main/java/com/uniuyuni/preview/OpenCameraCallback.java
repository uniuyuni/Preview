package com.uniuyuni.preview;

import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CaptureRequest;
import android.view.Surface;


import androidx.annotation.NonNull;

import java.util.ArrayList;

public class OpenCameraCallback extends CameraDevice.StateCallback {

    private final Surface mSurface;
    private CameraDevice mCameraDevice = null;
    private CameraCaptureSessionCallback mCameraCaptureSessionCallback = null;

    OpenCameraCallback(SurfaceTexture surfaceTexture) {
        mSurface = new Surface(surfaceTexture);
    }

    // 終了時に呼ぶ
    public void close() {
        if( mCameraCaptureSessionCallback != null ) {
            mCameraCaptureSessionCallback.close();
            mCameraCaptureSessionCallback = null;
        }
        if (mCameraDevice != null) {
            mCameraDevice.close();
            mCameraDevice = null;
        }
    }

    @Override
    public void onOpened(@NonNull CameraDevice cameraDevice) {

        // プレビュー用のSurfaceをリストに登録
        ArrayList<Surface> surfaceList = new ArrayList();
        surfaceList.add(mSurface);

        try {
            // プレビューリクエストの設定（SurfaceViewをターゲットに）
            CaptureRequest.Builder captureRequestBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureRequestBuilder.addTarget(mSurface);

            // キャプチャーセッションの開始(セッション開始後に第2引数のコールバッククラスが呼ばれる)
            mCameraCaptureSessionCallback = new CameraCaptureSessionCallback(captureRequestBuilder);
            cameraDevice.createCaptureSession(surfaceList, mCameraCaptureSessionCallback, null);

            // 保持
            mCameraDevice = cameraDevice;

        } catch (CameraAccessException e) {
            // エラー時の処理を記載
            cameraDevice.close();
            mCameraCaptureSessionCallback = null;
        }
    }

    @Override
    public void onDisconnected(CameraDevice cameraDevice) {
        // 切断時の処理を記載
        if( mCameraCaptureSessionCallback != null ) {
            mCameraCaptureSessionCallback.close();
            mCameraCaptureSessionCallback = null;
        }
        cameraDevice.close();
        mCameraDevice = null;
    }

    @Override
    public void onError(CameraDevice cameraDevice, int error) {
        // エラー時の処理を記載
        if( mCameraCaptureSessionCallback != null ) {
            mCameraCaptureSessionCallback.close();
            mCameraCaptureSessionCallback = null;
        }
        cameraDevice.close();
        mCameraDevice = null;
    }
}
