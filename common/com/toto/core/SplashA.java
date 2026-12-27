package com.toto.core;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

/** Direction A - kinetic typography: a light sweep reveals the wordmark, the heart strokes on, one bloom settles. */
public final class SplashA {
  public static final String TAG = "toto-splash-a";
  public static final int MS = 2760;

  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      ViewA v = new ViewA(a);
      v.setTag(TAG);
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class ViewA extends View {
    private static final int C0 = 0xFF221A42, C1 = 0xFF362A6E, C2 = 0xFF52419B;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private final Path seg = new Path();
    private Path heart;
    private Path[] letters;
    private RectF[] boxes;
    private float markW, markH, ox, oy, s, k, hx, hy;
    private float t = 0f;
    private ValueAnimator anim;

    ViewA(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      band.setStyle(Paint.Style.FILL);
      stroke.setStyle(Paint.Style.STROKE);
      stroke.setStrokeCap(Paint.Cap.ROUND);
      stroke.setStrokeJoin(Paint.Join.ROUND);
      stroke.setColor(0xFFF4EFFF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float smooth(float v) { return v * v * (3f - 2f * v); }
    private static int mix(int a, int b, float f) {
      int aa = (int) ((a >>> 24) + ((b >>> 24) - (a >>> 24)) * f);
      int rr = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
      int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
      int bb = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
      return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    private void build(int w, int h) {
      if (letters != null && markW == w * 0.72f) return;
      markW = w * 0.72f;
      s = markW / Mark.VB_W;
      markH = Mark.VB_H * s;
      ox = (w - markW) / 2f - Mark.VB_X * s;
      oy = h * 0.46f - markH / 2f - Mark.VB_Y * s;
      hx = ox + Mark.HEART_CX * s;
      hy = oy + Mark.HEART_CY * s;
      k = Mark.HEART_K * s;
      heart = Kit.path(Mark.HEART, 1f);
      letters = new Path[Mark.GLYPHS.length];
      boxes = new RectF[letters.length];
      for (int i = 0; i < letters.length; i++) {
        Path p = Kit.path(Mark.GLYPHS[i], s);
        p.offset(ox + Mark.GX * s, oy + Mark.GY * s);
        letters[i] = p;
        RectF r = new RectF();
        p.computeBounds(r, true);
        boxes[i] = r;
      }
    }

    public void play() {
      if (anim != null) return;
      anim = ValueAnimator.ofFloat(0f, MS);
      anim.setDuration((long) MS);
      anim.setInterpolator(new LinearInterpolator());
      anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(ValueAnimator a) {
          t = ((Float) a.getAnimatedValue()).floatValue();
          invalidate();
        }
      });
      anim.addListener(new AnimatorListenerAdapter() {
        public void onAnimationEnd(Animator a) {
          try {
            ViewGroup p = (ViewGroup) getParent();
            if (p != null) p.removeView(ViewA.this);
          } catch (Throwable e) { }
        }
      });
      anim.start();
    }

    public void setT(float ms) { t = ms; invalidate(); }
    public void stop() { if (anim != null) { anim.removeAllListeners(); anim.cancel(); anim = null; } }

    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      if (w <= 0 || h <= 0) return;
      build(w, h);
      float t = this.t;
      float out = 1f - clamp((t - 2450f) / 310f);
      if (out <= 0.001f) return;

      // deep, calm lavender - the gradient drifts very slowly
      float d = t / MS;
      fill.setShader(new LinearGradient(-w * 0.25f + d * w * 0.14f, -h * 0.08f, w * 1.05f, h * 1.02f - d * h * 0.08f,
          new int[]{C0, C1, C2}, new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
      fill.setAlpha((int) (255 * out));
      cv.drawRect(0, 0, w, h, fill);
      fill.setShader(null);

      // light sweep across the letterforms
      float sw = -0.18f + 1.36f * smooth(clamp((t - 140f) / 900f));
      float sx = ox + sw * markW;

      float fade = 1f - 0.85f * clamp((t - 1900f) / 420f);
      for (int i = 0; i < letters.length; i++) {
        RectF b = boxes[i];
        float rev = clamp((sx - b.left) / Math.max(1f, b.width() * 0.55f));
        fill.setColor(0xFFFFFFFF);
        fill.setAlpha((int) (255 * (0.08f + 0.92f * rev) * out * fade));
        cv.drawPath(letters[i], fill);
      }
      if (t > 140f && t < 1150f) {
        band.setShader(new LinearGradient(sx - markW * 0.045f, 0, sx + markW * 0.045f, 0,
            new int[]{0x00FFFFFF, 0xFFFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        band.setAlpha((int) (255 * out));
        for (Path p : letters) cv.drawPath(p, band);
        band.setShader(null);
      }

      // the heart draws itself with one fine stroke, then fills
      m.reset();
      m.setTranslate(-12f, -12f);
      m.postScale(k, k);
      m.postRotate(14f);
      m.postTranslate(hx, hy);
      scratch.reset();
      scratch.set(heart);
      scratch.transform(m);
      float u = smooth(clamp((t - 640f) / 620f));
      if (u > 0f) {
        PathMeasure pm = new PathMeasure(scratch, false);
        seg.reset();
        pm.getSegment(0f, pm.getLength() * u, seg, true);
        stroke.setStrokeWidth(Math.max(2.5f, 24f * k * 0.055f));
        stroke.setAlpha((int) (255 * out));
        cv.drawPath(seg, stroke);
      }
      float fh = clamp((t - 1240f) / 260f);
      if (fh > 0f) {
        fill.setColor(0xFFFFFFFF);
        fill.setAlpha((int) (255 * fh * out));
        cv.drawPath(scratch, fill);
      }

      // one soft bloom settles, then the app comes through
      float bl = clamp((t - 1560f) / 880f);
      if (bl > 0f) {
        float r = 24f * k * (1f + 16f * bl);
        fill.setShader(new RadialGradient(hx, hy, Math.max(1f, r),
            new int[]{0xFFFFFFFF, 0xF2F7F2FF, 0x00F7F2FF}, new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        fill.setAlpha((int) (255 * smooth(bl) * out));
        cv.drawCircle(hx, hy, r, fill);
        fill.setShader(null);
      }
    }
  }

  private SplashA() {}
}
