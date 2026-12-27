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

/** Direction C - structured motion: a hairline guide lays the baseline, the heart locks, the wordmark rises, the guide retracts. */
public final class SplashC {
  public static final String TAG = "toto-splash-c";
  public static final int MS = 2300;

  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      ViewC v = new ViewC(a);
      v.setTag(TAG);
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class ViewC extends View {
    private static final int C0 = 0xFF12101F, C1 = 0xFF1C1830, C2 = 0xFF17132A;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private Path heart;
    private Path[] letters;
    private float markW, ox, oy, s, k, hx, hy, cx, baseY;
    private float t = 0f;
    private ValueAnimator anim;

    ViewC(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      line.setStyle(Paint.Style.STROKE);
      line.setStrokeWidth(Math.max(1.5f, c.getResources().getDisplayMetrics().density));
      line.setColor(0xFFEDE7FF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
    private static float easeOut(float v) { float x = 1f - clamp(v); return 1f - x * x * x; }

    private void build(int w, int h) {
      if (letters != null && markW == w * 0.70f) return;
      markW = w * 0.70f;
      s = markW / Mark.VB_W;
      float markH = Mark.VB_H * s;
      ox = (w - markW) / 2f - Mark.VB_X * s;
      oy = h * 0.47f - markH / 2f - Mark.VB_Y * s;
      hx = ox + Mark.HEART_CX * s;
      hy = oy + Mark.HEART_CY * s;
      k = Mark.HEART_K * s;
      cx = w / 2f;
      heart = Kit.path(Mark.HEART, 1f);
      letters = new Path[Mark.GLYPHS.length];
      float bottom = 0f;
      for (int i = 0; i < letters.length; i++) {
        Path p = Kit.path(Mark.GLYPHS[i], s);
        p.offset(ox + Mark.GX * s, oy + Mark.GY * s);
        letters[i] = p;
        RectF r = new RectF();
        p.computeBounds(r, true);
        if (r.bottom > bottom) bottom = r.bottom;
      }
      baseY = bottom + 26f * (w / 1080f);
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
            if (p != null) p.removeView(ViewC.this);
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
      float a0 = 1f;

      fill.setShader(new LinearGradient(0, 0, w, h, new int[]{C0, C1, C2}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
      fill.setAlpha((int) (255 * a0));
      cv.drawRect(0, 0, w, h, fill);
      fill.setShader(null);

      // the guide: a hairline that lays the baseline, then retracts
      float draw = easeOut((t - 100f) / 420f);
      float retract = easeOut((t - 1300f) / 350f);
      float p = draw * (1f - retract);
      if (p > 0.001f) {
        float half = markW * 0.5f * p;
        line.setAlpha((int) (255 * 0.42f * a0 * (1f - retract)));
        cv.drawLine(cx - half, baseY, cx + half, baseY, line);
      }

      // the heart locks in with precision
      float hs = clamp((t - 420f) / 150f);
      if (hs > 0f) {
        float hf = 0.94f + 0.06f * easeOut(hs);
        m.reset();
        m.setTranslate(-12f, -12f);
        m.postScale(k * hf, k * hf);
        m.postRotate(14f);
        m.postTranslate(hx, hy);
        scratch.reset();
        scratch.set(heart);
        scratch.transform(m);
        fill.setColor(0xFFFFFFFF);
        fill.setAlpha((int) (255 * clamp((t - 420f) / 90f)));
        cv.drawPath(scratch, fill);
      }

      // the wordmark rises, one letter at a time, firm ease-out
      for (int i = 0; i < letters.length; i++) {
        float u = clamp((t - (560f + i * 90f)) / 340f);
        if (u <= 0f) continue;
        float e = easeOut(u);
        fill.setColor(0xFFFFFFFF);
        fill.setAlpha((int) (255 * clamp(u * 2.4f)));
        cv.save();
        cv.translate(0, (1f - e) * 46f * (w / 1080f));
        cv.drawPath(letters[i], fill);
        cv.restore();
      }
    }
  }

  private SplashC() {}
}
