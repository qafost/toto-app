package com.toto.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import java.util.Random;

/** جو الورقة: ضوءين بسرعات مختلفة، شعاع بيمشي، حبيبات، وفينييت على الحواف بس. */
public class Atmosphere extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint grain = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Matrix m = new Matrix();
  private Bitmap noise;
  private float scroll = 0f;
  private float beam = 0f;
  private float vignette = 0.18f;
  private boolean quiet = false;

  public Atmosphere(Context c) {
    super(c);
    setLayerType(View.LAYER_TYPE_HARDWARE, null);
    noise = noise(140, c.getResources().getDisplayMetrics().density);
    grain.setAlpha(13);
  }

  public void setScroll(float y, float max) {
    scroll = y;
    vignette = 0.18f + 0.24f * (max > 0 ? Math.min(1f, y / max) : 0f);
    invalidate();
  }

  public void setQuiet(boolean q) { quiet = q; invalidate(); }
  public void setBeam(float t) { beam = t; if (!quiet) invalidate(); }

  private static Bitmap noise(int dp, float d) {
    int n = Math.max(48, (int) (dp * d));
    Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
    int[] px = new int[n * n];
    Random r = new Random(7);
    for (int i = 0; i < px.length; i++) {
      int v = 120 + r.nextInt(120);
      px[i] = 0xFF000000 | (v << 16) | (v << 8) | v;
    }
    b.setPixels(px, 0, n, 0, 0, n, n);
    return b;
  }

  protected void onDraw(Canvas cv) {
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;

    // دافي فوق
    p.setShader(new RadialGradient(w * 0.72f, -h * 0.10f - scroll * 0.06f, w * 1.15f,
        new int[]{0x2EFFD9A8, 0x00FFD9A8}, null, Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, w, h, p);

    // بنفسجي تحت
    p.setShader(new RadialGradient(w * 0.2f, h * 1.06f + scroll * 0.03f, w * 1.25f,
        new int[]{0x2E9A7BFF, 0x009A7BFF}, null, Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, w, h, p);
    p.setShader(null);

    // شعاع بيعدي على الورقة
    if (!quiet) {
      float x = -w * 0.6f + beam * (w * 2.2f);
      p.setShader(new LinearGradient(x, 0, x + w * 0.55f, h * 0.28f,
          new int[]{0x0052FFFFFF, 0x52FFFFFF, 0x0052FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
      cv.save();
      cv.rotate(13f, w / 2f, h / 2f);
      cv.drawRect(-w, -h, w * 2f, h * 2f, p);
      cv.restore();
      p.setShader(null);
    }

    // حبيبات الورق
    m.reset();
    m.setScale(1f, 1f);
    grain.setShader(new android.graphics.BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    grain.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.MULTIPLY));
    cv.drawRect(0, 0, w, h, grain);
    grain.setXfermode(null);
    grain.setShader(null);

    // فينييت على الحواف
    p.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.62f,
        new int[]{0x00000000, 0x00000000, ((int) (vignette * 255)) << 24},
        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, w, h, p);
    p.setShader(null);
  }
}
