package com.uniuyuni.preview;

import java.util.List;

/**
 * プレビューのサイズ選択と表示変換の計算。Android の型を使わないので JVM の単体テストで確かめられる。
 * サイズは {幅, 高さ} の int 配列で、カメラの出力サイズと同じくセンサー向き (横長) で渡す。
 */
final class PreviewMath {

    /** プレビューの上限。Camera2 がプレビューで保証するのは 1080p まで。 */
    static final int MAX_WIDTH = 1920;
    static final int MAX_HEIGHT = 1080;

    private PreviewMath() {
    }

    /**
     * プレビュー用のサイズを選ぶ。最大サイズ (≒センサー全体) と縦横比が同じで 1080p に収まる最大のもの。
     * 無ければ 1080p に収まる最大のもの、それも無ければ最小のもの。sizes が空なら null。
     */
    static int[] choosePreviewSize(List<int[]> sizes) {
        if (sizes == null || sizes.isEmpty()) {
            return null;
        }
        int[] largest = sizes.get(0);
        int[] smallest = sizes.get(0);
        for (int[] s : sizes) {
            if (area(s) > area(largest)) largest = s;
            if (area(s) < area(smallest)) smallest = s;
        }
        int[] sameAspect = null;
        int[] fits = null;
        for (int[] s : sizes) {
            if (s[0] > MAX_WIDTH || s[1] > MAX_HEIGHT) continue;
            if (fits == null || area(s) > area(fits)) fits = s;
            boolean same = sameAspect(s, largest);
            if (same && (sameAspect == null || area(s) > area(sameAspect))) sameAspect = s;
        }
        if (sameAspect != null) return sameAspect;
        if (fits != null) return fits;
        return smallest;
    }

    // 1% までのずれは同じ縦横比とみなす (4080x3072 と 1440x1080 など)
    private static boolean sameAspect(int[] a, int[] b) {
        double ra = (double) a[0] / a[1];
        double rb = (double) b[0] / b[1];
        return Math.abs(ra - rb) <= 0.01 * rb;
    }

    private static long area(int[] s) {
        return (long) s[0] * s[1];
    }

    /**
     * TextureView に掛ける変換。TextureView は (端末の自然な向きに回された) 映像をビュー全体へ引き伸ばして描くので、
     * 1. 引き伸ばしを戻す: 中心を基準に (stretchX, stretchY) 倍
     * 2. 画面の回転を打ち消す: 中心を基準に rotation 度
     * 3. 縦横比を保ったままビューを覆う: 中心を基準に scale 倍 (はみ出た分は切れる)
     * の順に掛ける。
     */
    static final class Transform {
        final float stretchX;
        final float stretchY;
        final float rotation;
        final float scale;

        Transform(float stretchX, float stretchY, float rotation, float scale) {
            this.stretchX = stretchX;
            this.stretchY = stretchY;
            this.rotation = rotation;
            this.scale = scale;
        }
    }

    /**
     * @param viewW, viewH       TextureView の大きさ
     * @param bufferW, bufferH   プレビューのサイズ (センサー向き)
     * @param sensorOrientation  CameraCharacteristics.SENSOR_ORIENTATION (0/90/180/270)
     * @param displayDegrees     画面の回転 (0/90/180/270)
     */
    static Transform computeTransform(int viewW, int viewH, int bufferW, int bufferH,
                                      int sensorOrientation, int displayDegrees) {
        // カメラは映像を端末の自然な向きに回して渡すので、その向きでの映像の幅と高さ
        boolean sensorSideways = sensorOrientation % 180 != 0;
        float naturalW = sensorSideways ? bufferH : bufferW;
        float naturalH = sensorSideways ? bufferW : bufferH;

        // 画面が 90/270 度回っていれば、回転を打ち消した後の映像は幅と高さが入れ替わる
        boolean displaySideways = displayDegrees % 180 != 0;
        float shownW = displaySideways ? naturalH : naturalW;
        float shownH = displaySideways ? naturalW : naturalH;

        float scale = Math.max(viewW / shownW, viewH / shownH);
        return new Transform(naturalW / viewW, naturalH / viewH, -displayDegrees, scale);
    }
}
