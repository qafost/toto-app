package com.toto.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import com.toto.core.Kit;
import com.toto.core.Novels;
import java.io.File;

/** غلاف الرواية: صورة رمادية + duotone + سكريم + عنوان بالنسخ. */
public class Cover extends View {
  public Novels.Novel n;
  public float radiusDp = 18;
  public boolean showProgress = false;
  /** العنوان والكاتب بيتكتبوا تحت الغلاف في الألبوم، مش على الغلاف نفسه. */
  public boolean showText = false;
  public float progress = 0f;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path clip = new Path();
  private final RectF r = new RectF();
  private Bitmap bmp;

  public Cover(Context c) { super(c); t.setTypeface(Novels.naskh(c)); }

  public void bind(Novels.Novel v) {
    n = v;
    if (v != null) {
      bmp = load(v);
    }
    invalidate();
  }

  private Bitmap load(Novels.Novel v) {
    try {
      if (v.asset != null && v.asset.length() > 0) {
        try { return BitmapFactory.decodeStream(getContext().getAssets().open(v.asset)); } catch (Throwable e) { }
      }
      if (v.cover != null && v.cover.length() > 0) {
        File f = new File(v.cover);
        if (f.exists()) return BitmapFactory.decodeFile(f.getAbsolutePath());
      }
    } catch (Throwable e) { }
    return null;
  }

  protected void onDraw(Canvas cv) {
    int w = getWidth(), h = getHeight();
    if (w <= 0 || h <= 0) return;
    float rad = Kit.dpf(getContext(), radiusDp);
    r.set(0, 0, w, h);
    clip.reset();
    clip.addRoundRect(r, rad, rad, Path.Direction.CW);
    cv.save();
    cv.clipPath(clip);

    // 1. photo, flattened
    if (bmp != null) {
      float s = Math.max(w / (float) bmp.getWidth(), h / (float) bmp.getHeight());
      float dw = bmp.getWidth() * s, dh = bmp.getHeight() * s;
      ColorMatrix m = new ColorMatrix();
      m.setSaturation(0f);
      ColorMatrix c = new ColorMatrix(new float[]{
          1.08f, 0, 0, 0, -10, 0, 1.08f, 0, 0, -10, 0, 0, 1.08f, 0, -10, 0, 0, 0, 1, 0});
      m.postConcat(c);
      p.setColorFilter(new ColorMatrixColorFilter(m));
      cv.drawBitmap(bmp, null, new RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f), p);
      p.setColorFilter(null);
    } else {
      p.setShader(new LinearGradient(0, 0, w, h, new int[]{n == null ? 0xFF8B67FF : n.c1, n == null ? 0xFF5B3FE0 : n.c2}, null, Shader.TileMode.CLAMP));
      cv.drawRect(r, p);
      p.setShader(null);
    }

    // 2. duotone
    int a = n == null ? 0xFF8B67FF : n.c1, b = n == null ? 0xFF5B3FE0 : n.c2;
    p.setShader(new LinearGradient(0, h, w, 0, new int[]{a, b}, null, Shader.TileMode.CLAMP));
    p.setAlpha(bmp == null ? 90 : 150);
    cv.drawRect(r, p);
    p.setShader(null);
    p.setAlpha(255);

    // 3. bottom scrim + title, بس لما الغلاف هو اللي بيشيل الاسم
    if (showText) {
      p.setShader(new LinearGradient(0, h * 0.35f, 0, h, new int[]{0x00120C26, 0xCC120C26}, null, Shader.TileMode.CLAMP));
      cv.drawRect(r, p);
      p.setShader(null);
      float pad = Kit.dpf(getContext(), 13);
      String title = n == null ? "" : n.title;
      t.setColor(0xFFFFFFFF);
      t.setTextSize(Kit.dpf(getContext(), 19));
      t.setTextAlign(Paint.Align.RIGHT);
      t.setSubpixelText(true);
      String[] lines = wrap(title, w - pad * 2, 2);
      float lh = Kit.dpf(getContext(), 19) * 1.3f;
      float y = h - pad - Kit.dpf(getContext(), 12) - Kit.dpf(getContext(), 10) * 1.4f;
      for (int i = lines.length - 1; i >= 0; i--) {
        cv.drawText(lines[i], w - pad, y - (lines.length - 1 - i) * lh, t);
      }
      t.setColor(0xC7FFFFFF);
      t.setTextSize(Kit.dpf(getContext(), 10));
      cv.drawText(n == null ? "" : n.author, w - pad, h - pad, t);
    }

    // 5. hairline
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(Math.max(1f, Kit.dpf(getContext(), 1) / 3f));
    p.setColor(0x29FFFFFF);
    cv.drawRoundRect(new RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f), rad, rad, p);
    p.setStyle(Paint.Style.FILL);

    // 6. reading progress on the cover's bottom edge
    if (showProgress) {
      float ph = Kit.dpf(getContext(), 3);
      p.setColor(0x42FFFFFF);
      cv.drawRect(0, h - ph, w, h, p);
      p.setColor(0xFFFFFFFF);
      cv.drawRect(w - w * progress, h - ph, w, h, p);
    }
    cv.restore();
  }

  private String[] wrap(String s, float max, int maxLines) {
    if (s == null || s.length() == 0) return new String[]{""};
    java.util.List<String> out = new java.util.ArrayList<String>();
    String[] words = s.split(" ");
    StringBuilder line = new StringBuilder();
    for (String word : words) {
      String test = line.length() == 0 ? word : line + " " + word;
      if (t.measureText(test) > max && line.length() > 0) {
        out.add(line.toString());
        line = new StringBuilder(word);
        if (out.size() == maxLines - 1) break;
      } else line = new StringBuilder(test);
    }
    if (out.size() < maxLines && line.length() > 0) out.add(line.toString());
    return out.toArray(new String[0]);
  }
}
