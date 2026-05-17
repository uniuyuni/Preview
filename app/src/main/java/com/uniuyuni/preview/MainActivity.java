package com.uniuyuni.preview;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.os.Bundle;
import android.hardware.camera2.*;
import android.util.Size;
import android.view.TextureView;
import android.view.View;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private OpenCameraCallback mOpenCameraCallback = null;
    private TextureView mTextureView;

    private static final Comparator<Size> SizeComparator = new Comparator<Size>() {

        @Override
        public int compare(Size lhs, Size rhs) {
            int result = rhs.getWidth() - lhs.getWidth();
            if (result == 0) {
                result = rhs.getHeight() - lhs.getHeight();
            }
            return result;
        }
    };

    private void openCamera() {
        CameraManager cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);

        try {
            //カメラIDを取得（背面カメラを選択）
            String backCameraId = null;
            for (String cameraId : cameraManager.getCameraIdList()) {
                CameraCharacteristics chars
                        = cameraManager.getCameraCharacteristics(cameraId);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);

                if (facing != null && facing ==
                        CameraCharacteristics.LENS_FACING_BACK) {
                    backCameraId = cameraId;
                }
            }

            // キャプチャーサイズからテクスチャサイズを設定
            List<Size> previewSizes = Arrays.asList(
                    cameraManager.getCameraCharacteristics(backCameraId)
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    .getOutputSizes(SurfaceTexture.class));
            Collections.sort(previewSizes, SizeComparator);

            // アスペクト比の修正
            Matrix matrix = new Matrix();
            float tw = mTextureView.getWidth();
            float pw = previewSizes.get(0).getWidth();
            float th = mTextureView.getHeight();
            float ph = previewSizes.get(0).getHeight();
            matrix.postScale((pw/ph) / (ph/pw), 1.0f);
            mTextureView.setTransform( matrix );

            // カメラオープン(オープンに成功したときに第2引数のコールバッククラスが呼ばれる)
            mOpenCameraCallback = new OpenCameraCallback(mTextureView.getSurfaceTexture());
            cameraManager.openCamera(backCameraId, mOpenCameraCallback, null);

        } catch (CameraAccessException e) {
            //例外処理を記述
            mOpenCameraCallback = null;

        } catch (SecurityException e) {
            mOpenCameraCallback = null;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if( mOpenCameraCallback != null) {
            mOpenCameraCallback.close();
            mOpenCameraCallback = null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        // Check whether your app is running on a device that has a front-facing camera.
        if (getApplicationContext().getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_CAMERA_FRONT)) {
            // Continue with the part of your app's workflow that requires a
            // front-facing camera.
        } else {
            // Gracefully degrade your app experience.
            finish();
        }

        if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_DENIED) {
            requestPermissions(new String[]{ Manifest.permission.CAMERA }, 1);
        }

        // のっち含めたフルスクリーン
        getWindow().getDecorView().setSystemUiVisibility( View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN );

        setContentView(R.layout.activity_main);
        mTextureView = (TextureView) findViewById(R.id.camera2_texture);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mTextureView.isAvailable()) {
            openCamera();

        } else {

            mTextureView.setSurfaceTextureListener(
                    new TextureView.SurfaceTextureListener() {
                        @Override
                        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
                            return false;
                        }

                        @Override
                        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {

                        }

                        @Override
                        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {

                        }

                        @Override
                        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {
                            openCamera();
                        }

                    }
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch( requestCode ) {
            case 1 :
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // The user granted the permission.
                } else {
                    // The user canceled the choice or denied the permission.
                    finish();
                }
               break;
        }
    }
}