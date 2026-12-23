package com.uniuyuni.preview;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PreviewMathTest {

    private static final float EPS = 1e-4f;

    private static List<int[]> sizes(int[]... s) {
        return Arrays.asList(s);
    }

    @Test
    public void choosesLargestSameAspectWithin1080p() {
        // センサーは 4:3。1080p に収まる 4:3 の最大は 1440x1080
        int[] chosen = PreviewMath.choosePreviewSize(sizes(
                new int[]{4000, 3000}, new int[]{1920, 1080}, new int[]{1440, 1080}, new int[]{640, 480}));
        assertArrayEquals(new int[]{1440, 1080}, chosen);
    }

    @Test
    public void treatsNearlySameAspectAsSame() {
        // 4080x3072 (1.328) は 4:3 (1.333) とみなす
        int[] chosen = PreviewMath.choosePreviewSize(sizes(
                new int[]{4080, 3072}, new int[]{1920, 1080}, new int[]{1440, 1080}));
        assertArrayEquals(new int[]{1440, 1080}, chosen);
    }

    @Test
    public void fallsBackToLargestWithin1080pWhenNoSameAspect() {
        int[] chosen = PreviewMath.choosePreviewSize(sizes(
                new int[]{4000, 3000}, new int[]{1920, 1080}, new int[]{1280, 720}));
        assertArrayEquals(new int[]{1920, 1080}, chosen);
    }

    @Test
    public void fallsBackToSmallestWhenNothingFits() {
        int[] chosen = PreviewMath.choosePreviewSize(sizes(new int[]{4000, 3000}, new int[]{2560, 1920}));
        assertArrayEquals(new int[]{2560, 1920}, chosen);
    }

    @Test
    public void returnsNullForNoSizes() {
        assertNull(PreviewMath.choosePreviewSize(Collections.emptyList()));
        assertNull(PreviewMath.choosePreviewSize(null));
    }

    // 変換後に映像が画面に映る幅と高さ (3 段の変換を順に当てたもの)
    private static float[] shownSize(PreviewMath.Transform t, int viewW, int viewH) {
        float w = viewW * t.stretchX;
        float h = viewH * t.stretchY;
        if (Math.round(t.rotation) % 180 != 0) {
            float tmp = w;
            w = h;
            h = tmp;
        }
        return new float[]{w * t.scale, h * t.scale};
    }

    private static void assertCoversWithAspect(PreviewMath.Transform t, int viewW, int viewH, float aspect) {
        float[] shown = shownSize(t, viewW, viewH);
        // 縦横比が正しい
        assertEquals(aspect, shown[0] / shown[1], EPS);
        // 画面を覆い、少なくとも一辺はぴったり
        assertEquals(true, shown[0] >= viewW - EPS && shown[1] >= viewH - EPS);
        assertEquals(true, Math.abs(shown[0] - viewW) < EPS || Math.abs(shown[1] - viewH) < EPS);
    }

    @Test
    public void portraitPhoneCropsSidesOf4by3() {
        // 20:9 の縦持ち、4:3 の映像、センサー 90 度
        PreviewMath.Transform t = PreviewMath.computeTransform(1080, 2400, 1440, 1080, 90, 0);
        assertEquals(0f, t.rotation, EPS);
        // 縦持ちでは映像は 3:4 (縦長) で、高さに合わせて左右が切れる
        assertCoversWithAspect(t, 1080, 2400, 3f / 4f);
        assertEquals(1800f, shownSize(t, 1080, 2400)[0], 0.01f);
    }

    @Test
    public void landscapeUndoesDisplayRotation() {
        PreviewMath.Transform t90 = PreviewMath.computeTransform(2400, 1080, 1440, 1080, 90, 90);
        assertEquals(-90f, t90.rotation, EPS);
        assertCoversWithAspect(t90, 2400, 1080, 4f / 3f);

        PreviewMath.Transform t270 = PreviewMath.computeTransform(2400, 1080, 1440, 1080, 90, 270);
        assertEquals(-270f, t270.rotation, EPS);
        assertCoversWithAspect(t270, 2400, 1080, 4f / 3f);
    }

    @Test
    public void upsideDownPortraitRotates180() {
        PreviewMath.Transform t = PreviewMath.computeTransform(1080, 2400, 1440, 1080, 90, 180);
        assertEquals(-180f, t.rotation, EPS);
        assertCoversWithAspect(t, 1080, 2400, 3f / 4f);
    }

    @Test
    public void landscapeNaturalTabletKeepsSensorOrientation() {
        // 自然な向きが横の端末 (センサー 0 度) を横で持つ
        PreviewMath.Transform t = PreviewMath.computeTransform(2560, 1600, 1440, 1080, 0, 0);
        assertCoversWithAspect(t, 2560, 1600, 4f / 3f);
    }
}
