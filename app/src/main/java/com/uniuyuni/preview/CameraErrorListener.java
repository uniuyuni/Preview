package com.uniuyuni.preview;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/** カメラの失敗を利用者とログへ知らせる窓口。コールバックはメインスレッドで呼ばれる。 */
interface CameraErrorListener {
    void onCameraError(@StringRes int message, @Nullable Throwable cause);
}
