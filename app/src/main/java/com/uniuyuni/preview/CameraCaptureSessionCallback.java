package com.uniuyuni.preview;

import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CaptureRequest;

import androidx.annotation.NonNull;

public class CameraCaptureSessionCallback extends CameraCaptureSession.StateCallback {

    private final CaptureRequest.Builder mCaptureRequestBuilder;
    private final CameraErrorListener mErrorListener;
    private CameraCaptureSession mCameraCaptureSession = null;
    private boolean mClosed = false;

    CameraCaptureSessionCallback(CaptureRequest.Builder captureRequestBuilder, CameraErrorListener errorListener) {
        mCaptureRequestBuilder = captureRequestBuilder;
        mErrorListener = errorListener;
    }

    // 終了時に呼ぶ。セッションの用意が終わる前に呼ばれても、用意ができた時点で閉じる。
    public void close() {
        mClosed = true;
        if (mCameraCaptureSession != null) {
            mCameraCaptureSession.close();
            mCameraCaptureSession = null;
        }
    }

    @Override
    public void onConfigured(@NonNull CameraCaptureSession session) {
        if (mClosed) {
            session.close();
            return;
        }
        mCameraCaptureSession = session;
        try {
            // プレビューの開始
            session.setRepeatingRequest(mCaptureRequestBuilder.build(), null, null);
        } catch (CameraAccessException | IllegalStateException e) {
            // IllegalStateException: 直前にカメラが閉じられた
            close();
            mErrorListener.onCameraError(R.string.error_start_preview, e);
        }
    }

    @Override
    public void onConfigureFailed(@NonNull CameraCaptureSession session) {
        session.close();
        if (!mClosed) {
            mErrorListener.onCameraError(R.string.error_configure, null);
        }
    }
}
