package com.uniuyuni.preview;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.view.Display;
import android.view.Surface;
import android.view.TextureView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements CameraErrorListener {

    private static final String TAG = "Preview";
    private static final int REQUEST_CAMERA = 1;

    private TextureView mTextureView;
    private OpenCameraCallback mOpenCameraCallback = null;
    private boolean mResumed = false;

    // 開いているカメラの情報 (表示変換に使う)
    private int[] mPreviewSize = null;
    private int mSensorOrientation = 0;

    // 横向き⇔逆横向きのように Activity が作り直されない回転を拾う
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int displayId) {
        }

        @Override
        public void onDisplayRemoved(int displayId) {
        }

        @Override
        public void onDisplayChanged(int displayId) {
            updateTransform();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 背面カメラが無い端末では動かない
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA)) {
            finishWithMessage(R.string.error_no_back_camera, null);
            return;
        }

        // ノッチ含めたフルスクリーン
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_main);
        mTextureView = findViewById(R.id.camera2_texture);
        mTextureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
                openCameraIfReady();
            }

            @Override
            public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
                updateTransform();
            }

            @Override
            public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
                closeCamera();
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
            }
        });

        if (!hasCameraPermission()) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        mResumed = true;
        DisplayManager displayManager = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        displayManager.registerDisplayListener(mDisplayListener, null);
        openCameraIfReady();
    }

    @Override
    protected void onPause() {
        mResumed = false;
        DisplayManager displayManager = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        displayManager.unregisterDisplayListener(mDisplayListener);
        closeCamera();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_CAMERA) {
            return;
        }
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCameraIfReady();
        } else {
            finishWithMessage(R.string.error_permission_denied, null);
        }
    }

    private boolean hasCameraPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    // 再開中・権限あり・描画面あり・まだ開いていない、のときだけカメラを開く
    private void openCameraIfReady() {
        if (!mResumed || mOpenCameraCallback != null || !mTextureView.isAvailable() || !hasCameraPermission()) {
            return;
        }

        CameraManager cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            // 背面カメラの最初の 1 台 (多くの端末で標準のレンズ)
            String backCameraId = null;
            CameraCharacteristics chars = null;
            for (String cameraId : cameraManager.getCameraIdList()) {
                CameraCharacteristics c = cameraManager.getCameraCharacteristics(cameraId);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    backCameraId = cameraId;
                    chars = c;
                    break;
                }
            }
            if (backCameraId == null) {
                finishWithMessage(R.string.error_no_back_camera, null);
                return;
            }

            StreamConfigurationMap map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size[] outputSizes = map == null ? null : map.getOutputSizes(SurfaceTexture.class);
            List<int[]> sizes = new ArrayList<>();
            if (outputSizes != null) {
                for (Size s : outputSizes) {
                    sizes.add(new int[]{s.getWidth(), s.getHeight()});
                }
            }
            int[] previewSize = PreviewMath.choosePreviewSize(sizes);
            if (previewSize == null) {
                finishWithMessage(R.string.error_configure, null);
                return;
            }
            Integer sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION);
            mSensorOrientation = sensorOrientation == null ? 90 : sensorOrientation;
            mPreviewSize = previewSize;

            // 映像バッファの大きさをプレビューサイズに合わせてから Surface を作る
            SurfaceTexture surfaceTexture = mTextureView.getSurfaceTexture();
            surfaceTexture.setDefaultBufferSize(previewSize[0], previewSize[1]);
            updateTransform();

            mOpenCameraCallback = new OpenCameraCallback(new Surface(surfaceTexture), this);
            cameraManager.openCamera(backCameraId, mOpenCameraCallback, null);

        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            closeCamera();
            onCameraError(R.string.error_open, e);
        }
    }

    private void closeCamera() {
        if (mOpenCameraCallback != null) {
            mOpenCameraCallback.close();
            mOpenCameraCallback = null;
        }
    }

    // 縦横比を保って画面を覆い、画面の回転を打ち消す
    private void updateTransform() {
        if (mTextureView == null || mPreviewSize == null) {
            return;
        }
        int viewW = mTextureView.getWidth();
        int viewH = mTextureView.getHeight();
        if (viewW == 0 || viewH == 0) {
            return;
        }
        PreviewMath.Transform t = PreviewMath.computeTransform(viewW, viewH,
                mPreviewSize[0], mPreviewSize[1], mSensorOrientation, displayDegrees());
        float cx = viewW / 2f;
        float cy = viewH / 2f;
        Matrix matrix = new Matrix();
        matrix.postScale(t.stretchX, t.stretchY, cx, cy);
        matrix.postRotate(t.rotation, cx, cy);
        matrix.postScale(t.scale, t.scale, cx, cy);
        mTextureView.setTransform(matrix);
    }

    private int displayDegrees() {
        Display display;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display = getDisplay();
        } else {
            //noinspection deprecation
            display = getWindowManager().getDefaultDisplay();
        }
        switch (display == null ? Surface.ROTATION_0 : display.getRotation()) {
            case Surface.ROTATION_90:
                return 90;
            case Surface.ROTATION_180:
                return 180;
            case Surface.ROTATION_270:
                return 270;
            default:
                return 0;
        }
    }

    @Override
    public void onCameraError(@StringRes int message, @Nullable Throwable cause) {
        Log.e(TAG, getString(message), cause);
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_LONG).show();
    }

    private void finishWithMessage(@StringRes int message, @Nullable Throwable cause) {
        onCameraError(message, cause);
        finish();
    }
}
