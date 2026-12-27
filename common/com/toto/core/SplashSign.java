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
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

/** The heart writes her name, then becomes the assistant's presence. One master clock, 1500ms. */
public final class SplashSign {
  public static final String TAG = "toto-splash-sign";
  public static final int MS = 1500;
  /** where the assistant's presence sits on the home screen (px); set by the caller. */
  public static float slotCx = -1f, slotCy = -1f, slotR = 255f;

  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      V v = new V(a);
      v.setTag(TAG);
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class V extends View {
    private static final int FIELD = 0xFF2E2166;
    private static final int PALE = 0xFFF7F2FF;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private final Path heartP = Kit.path(Mark.HEART, 1f);
    private Path letters;
    private float dp, k, s, ox, oy, hx, hy, baseY, lockCx, lLeft, lRight;
    private float t = 0f;
    private ValueAnimator anim;

    V(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      glyph.setStyle(Paint.Style.FILL);
      glyph.setColor(0xFFFFFFFF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void build(int w, int h) {
      if (letters != null) return;
      dp = getResources().getDisplayMetrics().density;
      s = (168f * dp) / 1656f;              // the wordmark is 168dp wide
      k = 260f * s / 24f;                   // the heart in the lockup
      lockCx = w / 2f;
      float lockCy = h * 0.47f;
      ox = lockCx - (Mark.VB_X + Mark.VB_W / 2f) * s;
      oy = lockCy - (Mark.VB_Y + Mark.VB_H / 2f) * s;
      hx = ox + Mark.HEART_CX * s;
      hy = oy + Mark.HEART_CY * s;
      baseY = oy + (1166.8f) * s;
      letters = new Path();
      for (String d : Mark.GLYPHS) letters.addPath(Kit.path(d, s));
      letters.offset(ox + Mark.GX * s, oy + Mark.GY * s);
      RectF b = new RectF();
      letters.computeBounds(b, true);
      lLeft = b.left; lRight = b.right;
    }

    public void play() {
      if (anim != null) return;
      anim = ValueAnimator.ofFloat(0f, MS);
      anim.setDuration((long) MS);
      anim.setInterpolator(new LinearInterpolator());
      anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(ValueAnimator a) { t = ((Float) a.getAnimatedValue()).floatValue(); invalidate(); }
      });
      anim.addListener(new AnimatorListenerAdapter() {
        public void onAnimationEnd(Animator a) {
          try { ViewGroup p = (ViewGroup) getParent(); if (p != null) p.removeView(V.this); } catch (Throwable e) { }
        }
      });
      anim.start();
    }

    public void setT(float ms) { t = ms; invalidate(); }
    public void stop() { if (anim != null) { anim.removeAllListeners(); anim.cancel(); anim = null; } }

    private static float cl(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float bez(float p1x, float p1y, float p2x, float p2y, float x) {
      float lo = 0f, hi = 1f, tt = x;
      for (int i = 0; i < 8; i++) {
        tt = (lo + hi) / 2f;
        float u = 1f - tt;
        float bx = 3f * u * u * tt * p1x + 3f * u * tt * tt * p2x + tt * tt * tt;
        if (bx < x) lo = tt; else hi = tt;
      }
      float u = 1f - tt;
      return 3f * u * u * tt * p1y + 3f * u * tt * tt * p2y + tt * tt * tt;
    }
    private static float decel(float x) { return bez(0f, 0f, 0f, 1f, cl(x)); }
    private static float emphDecel(float x) { return bez(0.05f, 0.7f, 0.1f, 1f, cl(x)); }
    private static float emph(float x) {
      x = cl(x);
      return x < 0.5f ? 0.5f * bez(0.05f, 0f, 0.133f, 0.06f, x / 0.5f)
                      : 0.5f + 0.5f * bez(0.208f, 0.82f, 0.25f, 1f, (x - 0.5f) / 0.5f);
    }

    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      if (w <= 0 || h <= 0) return;
      build(w, h);
      float t = this.t;
      if (t >= MS) return;

      // 1. the dark lavender field, until the pale disc has taken over
      float fieldA = 1f - cl((t - 1140f) / 160f);
      if (fieldA > 0.001f) {
        fill.setShader(null);
        fill.setColor(FIELD);
        fill.setAlpha((int) (255 * fieldA));
        cv.drawRect(0, 0, w, h, fill);
      }

      // 2. the wordmark, revealed behind the travelling heart
      if (t < 960f) {
        glyph.setAlpha((int) (255 * (1f - decel((t - 760f) / 200f))));
        if (t >= 530f) {
          // reveal finished: the approved lockup, drawn clean with no mask on it
          glyph.setShader(null);
          cv.drawPath(letters, glyph);
        } else {
          float edge = heartX(t) + 6f * dp;
          float span = Math.max(1f, (lRight + 40f * dp) - lLeft);
          float e = cl((edge - lLeft) / span);
          float f0 = cl((edge - 20f * dp - lLeft) / span);
          if (e > 0.001f) {
            glyph.setShader(new LinearGradient(lLeft, 0, lRight + 40f * dp, 0,
                new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0x00FFFFFF},
                new float[]{0f, Math.max(f0, 0.001f), Math.max(e, 0.002f)}, Shader.TileMode.CLAMP));
            cv.drawPath(letters, glyph);
          }
          glyph.setShader(null);
        }
      }

      // 3. the heart: writes along the baseline, lifts into the lockup, then grows
      float hcx = heartX(t), hcy = heartY(t), hd = heartD(t);
      if (t >= 760f) {
        float bloom = emphDecel((t - 760f) / 380f);
        if (bloom > 0f) {
          float r = (34f + 966f * bloom) * dp;
          fill.setShader(null);
          fill.setColor(PALE);
          fill.setAlpha((int) (255 * cl((t - 760f) / 120f) * (1f - cl((t - 1200f) / 130f))));
          cv.drawCircle(hx, hy, r, fill);
        }
      }


      // 4. the presence disc rises, under the heart
      float fadeOut = 1f - cl((t - 1430f) / 70f);
      float pa = cl((t - 1240f) / 120f) * fadeOut;
      if (pa > 0f) {
        fill.setShader(null);
        fill.setColor(0xFFEDE7FF);
        fill.setAlpha((int) (255 * pa));
        cv.drawCircle(slotCx, slotCy, slotR * 0.62f, fill);
      }
      // 5. one heart for the whole sequence: it lands, grows, then settles into the presence slot
      float pcx, pcy, psize;
      boolean gradient = false;
      if (t < 1060f) {
        pcx = heartX(t); pcy = heartY(t); psize = heartD(t);
      } else {
        float u = emphDecel((t - 1060f) / 320f);
        pcx = hx + (slotCx - hx) * u;
        pcy = hy + (slotCy - hy) * u;
        float target = 2f * 0.42f * slotR;
        psize = (68f * dp) + (target - 68f * dp) * u;
        gradient = true;
      }
      drawHeart(cv, pcx, pcy, psize, gradient, fadeOut);

    }

    private float heartX(float t) {
      if (t < 70f) return lockCx - 84f * dp;
      if (t < 530f) return lockCx + (168f * dp) * emph((t - 70f) / 460f) - 84f * dp;
      if (t < 650f) { float e = emphDecel((t - 530f) / 120f); return (lockCx + 84f * dp) + (hx - (lockCx + 84f * dp)) * e; }
      return hx;
    }
    private float heartY(float t) {
      float travelY = baseY + 6f * dp;
      if (t < 530f) return travelY;
      if (t < 650f) { float e = emphDecel((t - 530f) / 120f); return travelY + (hy - travelY) * e; }
      return hy;
    }
    private float heartD(float t) {
      float travel = 34f * dp, lock = 260f * s;
      if (t < 70f) return travel * (0.94f + 0.06f * emphDecel(t / 70f));
      if (t < 530f) { float u = (t - 70f) / 460f; return travel * (1f + 0.06f * (float) Math.sin(Math.PI * cl(u))); }
      if (t < 650f) { float e = emphDecel((t - 530f) / 120f); return travel + (lock - travel) * e; }
      if (t < 800f) return lock;
      return lock + (68f * dp - lock) * emphDecel((t - 800f) / 260f);
    }

    private void drawHeart(Canvas cv, float cx, float cy, float dPx, boolean gradient, float alpha) {
      float kk = dPx / 24f;
      m.reset();
      m.setTranslate(-12f, -12f);
      m.postScale(kk, kk);
      m.postRotate(14f);
      m.postTranslate(cx, cy);
      scratch.reset();
      scratch.set(heartP);
      scratch.transform(m);
      if (gradient) {
        fill.setShader(new LinearGradient(cx - dPx, cy - dPx, cx + dPx, cy + dPx,
            new int[]{Kit.MID, Kit.PRIMARY, Kit.DEEP}, null, Shader.TileMode.CLAMP));
      } else {
        fill.setShader(null);
        fill.setColor(0xFFFFFFFF);
      }
      fill.setAlpha((int) (255 * cl(alpha)));
      cv.drawPath(scratch, fill);
      fill.setShader(null);
    }

  }

  private SplashSign() {}
}
