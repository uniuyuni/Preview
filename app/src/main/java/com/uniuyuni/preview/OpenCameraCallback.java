package com.uniuyuni.preview;

import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CaptureRequest;
import android.view.Surface;

import androidx.annotation.NonNull;

import java.util.Collections;

public class OpenCameraCallback extends CameraDevice.StateCallback {

    private final Surface mSurface;
    private final CameraErrorListener mErrorListener;
    private CameraDevice mCameraDevice = null;
    private CameraCaptureSessionCallback mCameraCaptureSessionCallback = null;
    private boolean mClosed = false;

    OpenCameraCallback(Surface surface, CameraErrorListener errorListener) {
        mSurface = surface;
        mErrorListener = errorListener;
    }

    // 終了時に呼ぶ。カメラが開き終わる前に呼ばれても、開いた時点で閉じる。
    public void close() {
        if (mClosed) {
            return;
        }
        mClosed = true;
        if (mCameraCaptureSessionCallback != null) {
            mCameraCaptureSessionCallback.close();
            mCameraCaptureSessionCallback = null;
        }
        if (mCameraDevice != null) {
            mCameraDevice.close();
            mCameraDevice = null;
        }
        mSurface.release();
    }

    @Override
    public void onOpened(@NonNull CameraDevice cameraDevice) {
        if (mClosed) {
            cameraDevice.close();
            return;
        }
        mCameraDevice = cameraDevice;
        try {
            // プレビューリクエストの設定
            CaptureRequest.Builder captureRequestBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureRequestBuilder.addTarget(mSurface);

            // キャプチャーセッションの開始 (minSdk 23 なので SessionConfiguration ではなく旧 API を使う)
            mCameraCaptureSessionCallback = new CameraCaptureSessionCallback(captureRequestBuilder, mErrorListener);
            //noinspection deprecation
            cameraDevice.createCaptureSession(Collections.singletonList(mSurface), mCameraCaptureSessionCallback, null);
        } catch (CameraAccessException | IllegalStateException e) {
            close();
            mErrorListener.onCameraError(R.string.error_start_preview, e);
        }
    }

    @Override
    public void onDisconnected(@NonNull CameraDevice cameraDevice) {
        boolean wasClosed = mClosed;
        cameraDevice.close();
        close();
        if (!wasClosed) {
            mErrorListener.onCameraError(R.string.error_disconnected, null);
        }
    }

    @Override
    public void onError(@NonNull CameraDevice cameraDevice, int error) {
        boolean wasClosed = mClosed;
        cameraDevice.close();
        close();
        if (wasClosed) {
            return;
        }
        switch (error) {
            case ERROR_CAMERA_IN_USE:
            case ERROR_MAX_CAMERAS_IN_USE:
                mErrorListener.onCameraError(R.string.error_in_use, null);
                break;
            case ERROR_CAMERA_DISABLED:
                mErrorListener.onCameraError(R.string.error_disabled, null);
                break;
            default:
                mErrorListener.onCameraError(R.string.error_camera, new RuntimeException("CameraDevice error " + error));
                break;
        }
    }
}
