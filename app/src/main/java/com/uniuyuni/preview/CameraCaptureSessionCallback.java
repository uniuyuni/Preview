package com.uniuyuni.preview;

import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CaptureRequest;

public class CameraCaptureSessionCallback extends CameraCaptureSession.StateCallback {

    private CameraCaptureSession mCameraCaptureSession = null;
    private final CaptureRequest.Builder mCaptureRequestBuilder;

    // 空のコールバック
    private class CaptureCallback extends CameraCaptureSession.CaptureCallback {
    }

    CameraCaptureSessionCallback(CaptureRequest.Builder captureRequestBuilder) {
        mCaptureRequestBuilder = captureRequestBuilder;
    }

    // 終了時に呼ぶ
    public void close() {
        if (mCameraCaptureSession != null) {
            mCameraCaptureSession.close();
            mCameraCaptureSession = null;
        }
    }

    @Override
    public void onConfigured(CameraCaptureSession session) {

        try {
            // プレビューの開始(撮影時に第2引数のコールバッククラスが呼ばれる)
            session.setRepeatingRequest(mCaptureRequestBuilder.build(), new CaptureCallback(), null);

            // 保持
            mCameraCaptureSession = session;

        } catch (CameraAccessException e) {
            session.close();
            mCameraCaptureSession = null;
        }
    }

    @Override
    public void onConfigureFailed(CameraCaptureSession session) {
        //失敗時の処理を記載
        session.close();
        mCameraCaptureSession = null;
    }
}