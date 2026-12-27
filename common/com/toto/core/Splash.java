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

/**
 * توتو's own launch animation. The heart leads; the wordmark gathers around it, beats once, and the
 * whole thing dissolves into the app. Nothing is delayed: the app is built underneath first, this
 * only sits on top of it for about a second.
 */
public final class Splash {
  public static final String TAG = "toto-splash";
  public static final int MS = 1060;

  /** Put the launch animation over a already-built activity. Safe to call more than once. */
  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      SplashView v = new SplashView(a);
      v.setTag(TAG);
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class SplashView extends View {
    private static final float BIG = 1.45f;
    private static final float INTRO_END = 210f;
    private static final float FLY_START = 190f, FLY_END = 600f;
    private static final float LET_START = 250f, LET_STAGGER = 75f, LET_DUR = 300f;
    private static final float BEAT1 = 640f, BEAT2 = 780f, BEAT_LEN = 170f;
    private static final float OUT_START = 880f, OUT_END = MS;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private Path heart;
    private Path[] letters;
    private LinearGradient grad;
    private int gradW, gradH;
    private float t = 0f;
    private ValueAnimator anim;

    SplashView(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      glyph.setStyle(Paint.Style.FILL);
      glyph.setColor(0xFFFFFFFF);
      ring.setStyle(Paint.Style.STROKE);
      ring.setColor(0xFFFFFFFF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void build() {
      if (letters != null) return;
      heart = Kit.path(Mark.HEART, 1f);
      letters = new Path[Mark.GLYPHS.length];
      for (int i = 0; i < letters.length; i++) letters[i] = Kit.path(Mark.GLYPHS[i], 1f);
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
            if (p != null) p.removeView(SplashView.this);
          } catch (Throwable e) { }
        }
      });
      anim.start();
    }

    /** Drive the timeline by hand (used to render preview frames). */
    public void setT(float ms) { t = ms; invalidate(); }
    public void stop() { if (anim != null) { anim.removeAllListeners(); anim.cancel(); anim = null; } }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float bell(float v) { return (v <= 0f || v >= 1f) ? 0f : (float) Math.sin(Math.PI * v); }
    private static float overshoot(float v) {
      if (v <= 0f) return 0f;
      if (v >= 1f) return 1f;
      float c = 1.7f;
      float x = v - 1f;
      return 1f + (c + 1f) * x * x * x + c * x * x;
    }

    protected void onDraw(Canvas cv) {
      build();
      int w = getWidth(), h = getHeight();
      if (w <= 0 || h <= 0) return;
      float t = this.t;
      float out = 1f - clamp((t - OUT_START) / (OUT_END - OUT_START));
      if (out <= 0.001f) return;

      // background: the brand gradient, same as the icon tile
      if (grad == null || gradW != w || gradH != h) {
        grad = new LinearGradient(0, 0, w, h,
            new int[]{0xFF8B67FF, 0xFF7C5CFF, 0xFF5B3FE0}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        gradW = w; gradH = h;
      }
      fill.setShader(grad);
      fill.setAlpha((int) (255 * out));
      cv.drawRect(0, 0, w, h, fill);
      fill.setShader(null);

      // where the mark sits on screen
      float markW = w * 0.74f;
      float s = markW / Mark.VB_W;
      float markH = Mark.VB_H * s;
      float ox = (w - markW) / 2f - Mark.VB_X * s;
      float oy = h * 0.46f - markH / 2f - Mark.VB_Y * s;
      float hx = ox + Mark.HEART_CX * s;
      float hy = oy + Mark.HEART_CY * s;
      float k = Mark.HEART_K * s;

      // the heart: born in the middle, flies to its place in the wordmark, then beats
      float f, cx, cy;
      if (t < FLY_START) {
        f = BIG * (0.55f + 0.45f * overshoot(clamp(t / INTRO_END)));
        cx = w / 2f;
        cy = h * 0.5f;
      } else {
        float v = clamp((t - FLY_START) / (FLY_END - FLY_START));
        float ev = v * v * (3f - 2f * v);
        f = BIG + (1f - BIG) * ev;
        cx = w / 2f + (hx - w / 2f) * ev;
        cy = h * 0.5f + (hy - h * 0.5f) * ev;
      }
      f += 0.10f * bell((t - BEAT1) / BEAT_LEN) + 0.07f * bell((t - BEAT2) / BEAT_LEN);
      float heartPx = 24f * k * f;

      float gs = 1f + 0.02f * bell((t - 620f) / 300f) + 0.06f * (1f - out);

      cv.save();
      cv.scale(gs, gs, w / 2f, h * 0.46f);

      // soft ring leaving the heart at the start
      float ur = clamp(t / 430f);
      if (ur > 0f && ur < 1f) {
        ring.setAlpha((int) (80 * (1f - ur) * out));
        ring.setStrokeWidth(Math.max(2f, heartPx * 0.022f));
        cv.drawCircle(cx, cy, heartPx * (0.55f + 1.6f * ur), ring);
      }

      // the letters rise into place, right to left
      for (int i = 0; i < letters.length; i++) {
        float u = clamp((t - (LET_START + i * LET_STAGGER)) / LET_DUR);
        if (u <= 0f) continue;
        float e = 1f - (1f - u) * (1f - u);
        glyph.setAlpha((int) (255 * e * out));
        cv.save();
        cv.translate(ox + Mark.GX * s, oy + Mark.GY * s + (1f - e) * markH * 0.09f);
        cv.scale(s, s);
        cv.drawPath(letters[i], glyph);
        cv.restore();
      }

      // the heart itself
      // Matrix.postXxx left-multiplies, so build the chain in reverse: centre, scale, tilt, place.
      m.reset();
      m.setTranslate(-12f, -12f);
      m.postScale(k * f, k * f);
      m.postRotate(14f);
      m.postTranslate(cx, cy);
      scratch.reset();
      scratch.set(heart);
      scratch.transform(m);
      fill.setColor(0xFFFFFFFF);
      fill.setAlpha((int) (255 * out));
      cv.drawPath(scratch, fill);

      cv.restore();
    }
  }

  private Splash() {}
}
