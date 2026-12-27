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
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

/** Direction B - focus pull: the mark resolves out of a soft bloom, the heart snaps in last, clean cut. */
public final class SplashB {
  public static final String TAG = "toto-splash-b";
  public static final int MS = 2400;

  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      ViewB v = new ViewB(a);
      v.setTag(TAG);
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class ViewB extends View {
    private static final int C0 = 0xFF2A2150, C1 = 0xFF3F3179, C2 = 0xFF5B3FE0;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private Path heart;
    private Path[] letters;
    private Path all;
    private float markW, ox, oy, s, k, hx, hy, cy0;
    private float t = 0f;
    private ValueAnimator anim;

    ViewB(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      glyph.setStyle(Paint.Style.FILL);
      glyph.setColor(0xFFFFFFFF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float easeOut(float v) { float x = 1f - clamp(v); return 1f - x * x * x; }

    private void build(int w, int h) {
      if (all != null && markW == w * 0.70f) return;
      markW = w * 0.70f;
      s = markW / Mark.VB_W;
      float markH = Mark.VB_H * s;
      ox = (w - markW) / 2f - Mark.VB_X * s;
      oy = h * 0.47f - markH / 2f - Mark.VB_Y * s;
      hx = ox + Mark.HEART_CX * s;
      hy = oy + Mark.HEART_CY * s;
      k = Mark.HEART_K * s;
      cy0 = h * 0.47f;
      heart = Kit.path(Mark.HEART, 1f);
      letters = new Path[Mark.GLYPHS.length];
      all = new Path();
      for (int i = 0; i < letters.length; i++) {
        Path p = Kit.path(Mark.GLYPHS[i], s);
        p.offset(ox + Mark.GX * s, oy + Mark.GY * s);
        letters[i] = p;
        all.addPath(p);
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
            if (p != null) p.removeView(ViewB.this);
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
      if (t >= MS) return;

      // background: same lavender family, pushing in a hair (depth, not zoom)
      float push = 1f + 0.045f * (t / MS);
      cv.save();
      cv.scale(push, push, w / 2f, h / 2f);
      fill.setShader(new LinearGradient(-w * 0.2f, -h * 0.1f, w * 1.1f, h * 1.05f,
          new int[]{C0, C1, C2}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
      fill.setAlpha(255);
      cv.drawRect(-w * 0.1f, -h * 0.1f, w * 1.1f, h * 1.1f, fill);
      fill.setShader(null);
      cv.restore();

      // the wordmark resolves out of a soft bloom
      float res = easeOut(t / 1500f);
      float r = (1f - res) * 62f;
      float sc = 1f + 0.085f * (1f - res);
      float a = clamp(t / 300f);

      cv.save();
      cv.scale(sc, sc, w / 2f, cy0);
      if (r < 0.6f) {
        glyph.setAlpha((int) (255 * a));
        cv.drawPath(all, glyph);
      } else {
        int taps = 12;
        for (int i = 0; i < taps; i++) {
          double ang = i * (Math.PI * 2 / taps);
          float dx = (float) Math.cos(ang) * r;
          float dy = (float) Math.sin(ang) * r;
          glyph.setAlpha((int) (255 * a * 0.085f));
          cv.save(); cv.translate(dx, dy); cv.drawPath(all, glyph); cv.restore();
          cv.save(); cv.translate(dx * 0.55f, dy * 0.55f); cv.drawPath(all, glyph); cv.restore();
          cv.save(); cv.translate(dx * 0.22f, dy * 0.22f); cv.drawPath(all, glyph); cv.restore();
        }
      }
      cv.restore();

      // the heart lands last, crisp
      float hs = clamp((t - 1500f) / 115f);
      if (hs > 0f) {
        float hf = 1.18f - 0.18f * easeOut(hs);
        m.reset();
        m.setTranslate(-12f, -12f);
        m.postScale(k * hf, k * hf);
        m.postRotate(14f);
        m.postTranslate(hx, hy);
        scratch.reset();
        scratch.set(heart);
        scratch.transform(m);
        fill.setColor(0xFFFFFFFF);
        fill.setAlpha((int) (255 * clamp(hs * 4f)));
        cv.drawPath(scratch, fill);
      }
    }
  }

  private SplashB() {}
}
