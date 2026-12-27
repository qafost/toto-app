package com.toto.core;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.os.Build;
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

/** The heart writes her name, beats twice, and the camera dives into it: the app comes out of the zoom. */
public final class SplashPortal {
  public static final String TAG = "toto-splash-portal";
  public static final int MS = 2150;

  public static void attach(Activity a) {
    try {
      ViewGroup cv = (ViewGroup) a.findViewById(android.R.id.content);
      if (cv == null || cv.findViewWithTag(TAG) != null) return;
      View appRoot = cv.getChildCount() > 0 ? cv.getChildAt(0) : null;
      V v = new V(a);
      v.setTag(TAG);
      v.bind(appRoot, a.getWindow());
      cv.addView(v, new ViewGroup.LayoutParams(-1, -1));
      v.play();
    } catch (Throwable t) { }
  }

  public static final class V extends View {
    private static final int FIELD = 0xFF7C5CFF;
    private static final int G0 = 0xFF8B67FF, G1 = 0xFF7C5CFF, G2 = 0xFF5B3FE0;
    /** the pen path through the letterforms, in wordmark units: dots, stem, bowl loop, tail. */
    private static final float[] TRAIL = {
    1594f, 219f, 1434f, 218f, 1530f, 290f, 1568f, 371f, 1545f, 520f, 1500f, 665f, 
    1430f, 775f, 1355f, 815f, 1295f, 805f, 1178.4f, 805.7f, 1208.0f, 784.9f, 1231.8f, 757.6f, 
    1248.2f, 725.3f, 1256.4f, 690.0f, 1255.8f, 653.8f, 1246.4f, 618.8f, 1228.8f, 587.2f, 1204.1f, 560.7f, 
    1173.7f, 540.9f, 1139.5f, 529.1f, 1103.4f, 526.0f, 1067.6f, 531.7f, 1034.3f, 545.8f, 1005.4f, 567.6f, 
    982.6f, 595.8f, 967.3f, 628.6f, 960.4f, 664.1f, 962.3f, 700.3f, 972.8f, 734.9f, 991.5f, 766.0f, 
    1017.1f, 791.6f, 1048.2f, 810.3f, 1082.8f, 820.8f, 1090f, 905f, 1035f, 968f, 960f, 1010f, 
    885f, 1040f, 880f, 1030f, 872f, 900f, 858f, 720f, 842f, 520f, 800f, 330f, 
    754f, 219f, 594f, 218f, 690f, 290f, 728f, 371f, 705f, 520f, 660f, 665f, 
    590f, 775f, 515f, 815f, 455f, 805f, 338.4f, 805.7f, 368.0f, 784.9f, 391.8f, 757.6f, 
    408.2f, 725.3f, 416.4f, 690.0f, 415.8f, 653.8f, 406.4f, 618.8f, 388.8f, 587.2f, 364.1f, 560.7f, 
    333.7f, 540.9f, 299.5f, 529.1f, 263.4f, 526.0f, 227.6f, 531.7f, 194.3f, 545.8f, 165.4f, 567.6f, 
    142.6f, 595.8f, 127.3f, 628.6f, 120.4f, 664.1f, 122.3f, 700.3f, 132.8f, 734.9f, 151.5f, 766.0f, 
    177.1f, 791.6f, 208.2f, 810.3f, 242.8f, 820.8f, 250f, 905f, 195f, 968f, 120f, 1010f, 
    45f, 1040f
    };
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint field = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path scratch = new Path();
    private final Path heartP = Kit.path(Mark.HEART, 1f);
    private Path letters;
    private Path trail;
    private PathMeasure trailPm;
    private final Path seg = new Path();
    private final Path ink = new Path();
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] pos = new float[2];
    private final float[] pos2 = new float[2];
    private float trailLen, brushR;
    private float dp, s, ox, oy, baseY, lLeft, lRight, cxp, cyp;
    private float t = 0f;
    private ValueAnimator anim;
    private View appRoot;
    private android.view.Window win;

    V(Context c) {
      super(c);
      fill.setStyle(Paint.Style.FILL);
      glyph.setStyle(Paint.Style.FILL);
      glyph.setColor(0xFFFFFFFF);
      setFocusable(false);
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static void smooth(Path out, float[] p) {
      int n = p.length / 2;
      if (n < 2) return;
      out.moveTo(p[0], p[1]);
      for (int i = 0; i < n - 1; i++) {
        float x0 = p[Math.max(0, i - 1) * 2], y0 = p[Math.max(0, i - 1) * 2 + 1];
        float x1 = p[i * 2], y1 = p[i * 2 + 1];
        float x2 = p[(i + 1) * 2], y2 = p[(i + 1) * 2 + 1];
        float x3 = p[Math.min(n - 1, i + 2) * 2], y3 = p[Math.min(n - 1, i + 2) * 2 + 1];
        out.cubicTo(x1 + (x2 - x0) / 6f, y1 + (y2 - y0) / 6f,
                    x2 - (x3 - x1) / 6f, y2 - (y3 - y1) / 6f, x2, y2);
      }
    }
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
    private static int mix(int a, int b, float f) {
      int rr = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * f);
      int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * f);
      int bb = (int) ((a & 255) + ((b & 255) - (a & 255)) * f);
      return 0xFF000000 | (rr << 16) | (gg << 8) | bb;
    }
    private static float decel(float x) { return bez(0f, 0f, 0f, 1f, cl(x)); }
    private static float emphDecel(float x) { return bez(0.05f, 0.7f, 0.1f, 1f, cl(x)); }
    private static float emph(float x) {
      x = cl(x);
      return x < 0.5f ? 0.5f * bez(0.05f, 0f, 0.133f, 0.06f, x / 0.5f)
                      : 0.5f + 0.5f * bez(0.208f, 0.82f, 0.25f, 1f, (x - 0.5f) / 0.5f);
    }

    private void build(int w, int h) {
      if (letters != null) return;
      dp = getResources().getDisplayMetrics().density;
      s = (168f * dp) / 1656f;
      float markH = Mark.VB_H * s;
      float lockCx = w / 2f;
      float lockCy = h * 0.46f;
      ox = lockCx - (Mark.VB_X + Mark.VB_W / 2f) * s;
      oy = lockCy - (Mark.VB_Y + Mark.VB_H / 2f) * s;
      baseY = oy + 1166.8f * s;
      letters = new Path();
      for (String d : Mark.GLYPHS) letters.addPath(Kit.path(d, s));
      letters.offset(ox + Mark.GX * s, oy + Mark.GY * s);
      float tx0 = ox + Mark.GX * s, ty0 = oy + Mark.GY * s;
      float[] pts = new float[TRAIL.length];
      for (int i = 0; i < TRAIL.length; i += 2) {
        pts[i] = TRAIL[i] * s + tx0;
        pts[i + 1] = TRAIL[i + 1] * s + ty0;
      }
      trail = new Path();
      smooth(trail, pts);
      trailPm = new PathMeasure(trail, false);
      trailLen = trailPm.getLength();
      brushR = 125f * s;
      brush.setStyle(Paint.Style.STROKE);
      brush.setStrokeWidth(2f * brushR);
      brush.setStrokeCap(Paint.Cap.ROUND);
      brush.setStrokeJoin(Paint.Join.ROUND);
      RectF b = new RectF();
      letters.computeBounds(b, true);
      lLeft = b.left;
      lRight = b.right;
      cxp = w / 2f;
      cyp = h * 0.47f;
    }

    private boolean darkIcons = false;

    void bind(View root, android.view.Window w) {
      appRoot = root;
      win = w;
      edgeToEdge();
      pad(root);
      icons(false);
    }

    /** the window goes edge to edge so the gradient runs under both bars */
    private void edgeToEdge() {
      try {
        if (win == null) return;
        if (Build.VERSION.SDK_INT >= 30) win.setDecorFitsSystemWindows(false);
        else win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        win.setStatusBarColor(0x00000000);
        win.setNavigationBarColor(0x00000000);
        if (Build.VERSION.SDK_INT >= 29) {
          win.setStatusBarContrastEnforced(false);
          win.setNavigationBarContrastEnforced(false);
          win.setNavigationBarDividerColor(0x00000000);
        }
      } catch (Throwable e) { }
    }

    /** the app's own screens keep their old placement: the bars sit over its background */
    private void pad(final View root) {
      try {
        if (root == null) return;
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
          public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets in) {
            int l = 0, t = 0, r = 0, b = 0;
            try {
              if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = in.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout()
                    | android.view.WindowInsets.Type.ime());
                l = i.left; t = i.top; r = i.right; b = i.bottom;
              } else {
                l = in.getSystemWindowInsetLeft();
                t = in.getSystemWindowInsetTop();
                r = in.getSystemWindowInsetRight();
                b = in.getSystemWindowInsetBottom();
              }
            } catch (Throwable e) { }
            v.setPadding(l, t, r, b);
            return in;
          }
        });
        root.requestApplyInsets();
      } catch (Throwable e) { }
    }

    /** white icons on the gradient, dark icons once the app is behind them */
    private void icons(boolean dark) {
      try {
        if (win == null || dark == darkIcons) return;
        darkIcons = dark;
        if (Build.VERSION.SDK_INT >= 30) {
          android.view.WindowInsetsController c = win.getInsetsController();
          if (c != null) {
            int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            c.setSystemBarsAppearance(dark ? mask : 0, mask);
          }
        } else {
          int f = win.getDecorView().getSystemUiVisibility();
          if (dark) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
          else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
          if (Build.VERSION.SDK_INT >= 26) {
            if (dark) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            else f &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
          }
          win.getDecorView().setSystemUiVisibility(f);
        }
      } catch (Throwable e) { }
    }

    /** the app rises out of the zoom: same curve the video was rendered with */
    private void drive(float ms, int w, int h) {
      if (appRoot == null) return;
      float p = cl((ms - 1980f) / 420f);
      float e = 1f - (1f - p) * (1f - p) * (1f - p);
      appRoot.setPivotX(w / 2f);
      appRoot.setPivotY(h / 2f);
      appRoot.setScaleX(1.55f - 0.55f * e);
      appRoot.setScaleY(1.55f - 0.55f * e);
      appRoot.setAlpha(cl((ms - 1980f) / 110f));
      if (ms >= 2000f) icons(true);
    }

    private void settle() {
      if (appRoot == null) return;
      appRoot.setScaleX(1f);
      appRoot.setScaleY(1f);
      appRoot.setAlpha(1f);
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
          settle();
          icons(true);
          try { ViewGroup p = (ViewGroup) getParent(); if (p != null) p.removeView(V.this); } catch (Throwable e) { }
        }
      });
      anim.start();
    }

    public void setT(float ms) { t = ms; invalidate(); }
    public void stop() {
      if (anim != null) { anim.removeAllListeners(); anim.cancel(); anim = null; }
      settle();
      icons(true);
    }

    private float heartX(float t) {
      float startX = lRight + 8f * dp, endX = lLeft - 8f * dp;
      if (t < 900f) return startX + (endX - startX) * emph(t / 900f);
      if (t < 1150f) return endX + (cxp - endX) * emph((t - 900f) / 250f);
      return cxp;
    }
    private float heartY(float t) {
      if (t < 900f) return baseY + 8f * dp;
      if (t < 1150f) return (baseY + 8f * dp) + (cyp - (baseY + 8f * dp)) * emph((t - 900f) / 250f);
      return cyp;
    }
    private float beat(float t) {
      float a = (t - 1150f) / 190f, b = (t - 1400f) / 190f;
      float e = 0f;
      if (a > 0f && a < 1f) e += (float) Math.sin(Math.PI * a);
      if (b > 0f && b < 1f) e += (float) Math.sin(Math.PI * b);
      return e;
    }
    private float heartSize(float t) { return 34f * dp * (1f + 0.20f * beat(t)); }

    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      if (w <= 0 || h <= 0) return;
      build(w, h);
      float t = this.t;
      drive(t, w, h);
      if (t >= MS) return;
      float out = 1f - cl((t - 2000f) / 150f);
      if (out <= 0.001f) return;

      float light = emphDecel((t - 1580f) / 520f);
      float cam = 1f + 25f * light;
      cv.save();
      cv.scale(cam, cam, cxp, cyp);

      float gx = 0.81f * w, gy = 1.158f * h;
      float k = (0.81f * w * w + 1.158f * h * h) / (gx * gx + gy * gy);
      field.setShader(new LinearGradient(0, 0, gx * k, gy * k,
          new int[]{mix(G0, 0xFFF6F3FF, light), mix(G1, 0xFFF6F3FF, light), mix(G2, 0xFFF6F3FF, light)},
          new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
      field.setAlpha((int) (255 * out));
      cv.drawRect(-w, -h, w * 2f, h * 2f, field);

      // the heart writes the name: the ink follows it along one continuous path
      float p = cl(t / 900f);
      float hx, hy, rot;
      trailPm.getPosTan(trailLen * p, pos, null);
      if (t < 900f) {
        hx = pos[0]; hy = pos[1]; rot = 14f;
      } else {
        float e = emph(cl((t - 900f) / 250f));
        hx = pos[0] + (cxp - pos[0]) * e;
        hy = pos[1] + (cyp - pos[1]) * e;
        rot = 14f * (1f - e);
      }
      if (p > 0.0001f) {
        float wf = 1f - cl((t - 1150f) / 180f);
        if (wf > 0.001f) {
          seg.reset();
          ink.reset();
          float lag = 160f * s * (1f - p * p);
          float head = Math.max(0f, trailLen * p - lag);
          trailPm.getSegment(0f, head, seg, true);
          trailPm.getPosTan(head, pos2, null);
          brush.getFillPath(seg, ink);
          cv.save();
          cv.clipPath(ink);
          // soft wet edge right behind the pen, so the ink never steps frame to frame
          glyph.setShader(new RadialGradient(pos2[0], pos2[1], 100f * s,
              new int[]{0x00FFFFFF, 0xFFFFFFFF}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
          glyph.setAlpha((int) (255 * out * wf));
          cv.drawPath(letters, glyph);
          glyph.setShader(null);
          cv.restore();
        }
      }

      // the heart: beats with a squash, then the camera dives in
      float d = heartSize(t);
      float b = beat(t);
      float sx = 1f + 0.06f * b, sy = 1f - 0.05f * b;
      cv.save();
      cv.scale(sx, sy, hx, hy);
      drawHeart(cv, hx, hy, d, out, cl((light - 0.45f) / 0.55f), rot);
      cv.restore();

      cv.restore();
    }

    private void drawHeart(Canvas cv, float cx, float cy, float dPx, float alpha, float conv, float rot) {
      float kk = dPx / 24f;
      m.reset();
      m.setTranslate(-12f, -12f);
      m.postScale(kk, kk);
      m.postRotate(rot);
      m.postTranslate(cx, cy);
      scratch.reset();
      scratch.set(heartP);
      scratch.transform(m);
      fill.setShader(null);
      fill.setColor(mix(0xFFFFFFFF, 0xFFF6F3FF, conv));
      fill.setAlpha((int) (255 * cl(alpha)));
      cv.drawPath(scratch, fill);
    }
  }

  private SplashPortal() {}
}
