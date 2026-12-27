package com.toto.core;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;

/** توتو design tokens + small widgets. Flat, one accent, no borders, no shadows on content. */
public final class Kit {
  public static final int DEEP = 0xFF5B3FE0;
  public static final int PRIMARY = 0xFF7C5CFF;
  public static final int MID = 0xFF8B67FF;
  public static final int LIGHT = 0xFFA98BFF;
  public static final int L200 = 0xFFC9B8FF;
  public static final int L100 = 0xFFEDE7FF;
  public static final int TINT = 0xFFEFE8FF;
  public static final int HALO = 0xFFF4EEFF;
  public static final int SURFACE = 0xFFFCFAFF;
  public static final int INK = 0xFF171233;
  public static final int INK60 = 0xFF6E6890;
  public static final int INK40 = 0xFF9A94B8;
  public static final int INACTIVE = 0xFF8A83A8;
  public static final int OK = 0xFF23986F;
  public static final int WARNC = 0xFFE0A03C;

  private static final HashMap<Integer, Typeface> fonts = new HashMap<Integer, Typeface>();

  public static int dp(Context c, float v) {
    float d = c.getResources().getDisplayMetrics().density;
    return Math.round(v * d);
  }
  public static float dpf(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

  public static Typeface font(Context c, int w) {
    Integer k = Integer.valueOf(w);
    Typeface t = fonts.get(k);
    if (t != null) return t;
    String f = w >= 700 ? "fonts/nssb700.ttf" : (w >= 600 ? "fonts/nssb600.ttf" : (w >= 500 ? "fonts/nssb500.ttf" : "fonts/nssb400.ttf"));
    try { t = Typeface.createFromAsset(c.getAssets(), f); } catch (Throwable e) { t = null; }
    if (t == null) t = Typeface.create(Typeface.SANS_SERIF, w >= 600 ? Typeface.BOLD : Typeface.NORMAL);
    fonts.put(k, t);
    return t;
  }

  public static TextView text(Context c, String s, float sp, int color, int w) {
    return text(c, s, sp, color, w, Gravity.CENTER_VERTICAL | Gravity.RIGHT);
  }

  public static TextView text(Context c, String s, float sp, int color, int w, int gravity) {
    TextView v = new TextView(c);
    v.setText(s);
    v.setTextSize(sp);
    v.setTextColor(color);
    v.setTypeface(font(c, w));
    v.setIncludeFontPadding(false);
    v.setGravity(gravity);
    v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    v.setLineSpacing(dpf(c, 3), 1f);
    return v;
  }

  /** the app's own background: a soft lavender gradient, the same family as the icon tile. */
  public static GradientDrawable bgGrad(Context c) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        new int[]{0xFFF8F4FF, 0xFFF1EAFF, 0xFFE9DFFF});
    return d;
  }

  public static GradientDrawable bg(int color, float radiusDp, Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dpf(c, radiusDp));
    return d;
  }

  /** hairline edge instead of a shadow: same fill, a 1dp lavender line */
  public static GradientDrawable bg(int color, float radiusDp, int strokeColor, float strokeDp, Context c) {
    GradientDrawable d = bg(color, radiusDp, c);
    d.setStroke(Math.max(1, Math.round(dpf(c, strokeDp))), strokeColor);
    return d;
  }

  public static GradientDrawable grad(float radiusDp, Context c) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{MID, PRIMARY, DEEP});
    d.setCornerRadius(dpf(c, radiusDp));
    return d;
  }

  public static GradientDrawable card(float radiusDp, Context c) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFF4EEFF, 0xFFE9E0FF});
    d.setCornerRadius(dpf(c, radiusDp));
    return d;
  }

  /** soft floating shadow, only for the composer and the bottom bar */
  public static void floatShadow(View v) {
    try { v.setElevation(dpf(v.getContext(), 14)); } catch (Throwable t) { }
  }

  public static LinearLayout col(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    return l;
  }

  public static LinearLayout row(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.HORIZONTAL);
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  public static View space(Context c, int hDp) {
    View v = new View(c);
    v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
    return v;
  }

  public static View stretch(Context c, int wDp, int hDp) {
    View v = new View(c);
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), dp(c, hDp)));
    return v;
  }

  public static TextView primaryButton(Context c, String label, View.OnClickListener l) {
    TextView b = text(c, label, 16, Color.WHITE, 600, Gravity.CENTER);
    b.setBackground(grad(999, c));
    b.setGravity(Gravity.CENTER);
    b.setPadding(dp(c, 28), dp(c, 14), dp(c, 28), dp(c, 14));
    b.setOnClickListener(l);
    return b;
  }

  public static TextView tonalButton(Context c, String label, View.OnClickListener l) {
    TextView b = text(c, label, 16, DEEP, 600, Gravity.CENTER);
    b.setBackground(bg(L100, 999, c));
    b.setGravity(Gravity.CENTER);
    b.setPadding(dp(c, 24), dp(c, 12), dp(c, 24), dp(c, 12));
    b.setOnClickListener(l);
    return b;
  }

  // ---------- svg path ----------
  public static Path path(String d, float scale) {
    Path p = new Path();
    try { new SvgPath(d, p, scale).run(); } catch (Throwable t) { }
    return p;
  }

  private static final class SvgPath {
    private final String s; private final Path p; private final float k;
    private int i = 0; private float cx = 0, cy = 0, sx = 0, sy = 0; private char last = ' ';
    SvgPath(String s, Path p, float k) { this.s = s; this.p = p; this.k = k; }
    void run() {
      char cmd = 0;
      while (true) {
        skip();
        if (i >= s.length()) break;
        char ch = s.charAt(i);
        if (Character.isLetter(ch)) { cmd = ch; i++; }
        else if (cmd == 0) { i++; continue; }
        switch (cmd) {
          case 'M': { float x = n(), y = n(); cx = x; cy = y; sx = x; sy = y; p.moveTo(x * k, y * k); cmd = 'L'; break; }
          case 'm': { float x = cx + n(), y = cy + n(); cx = x; cy = y; sx = x; sy = y; p.moveTo(x * k, y * k); cmd = 'l'; break; }
          case 'L': { float x = n(), y = n(); cx = x; cy = y; p.lineTo(x * k, y * k); break; }
          case 'l': { float x = cx + n(), y = cy + n(); cx = x; cy = y; p.lineTo(x * k, y * k); break; }
          case 'H': { float x = n(); cx = x; p.lineTo(x * k, cy * k); break; }
          case 'h': { float x = cx + n(); cx = x; p.lineTo(x * k, cy * k); break; }
          case 'V': { float y = n(); cy = y; p.lineTo(cx * k, y * k); break; }
          case 'v': { float y = cy + n(); cy = y; p.lineTo(cx * k, y * k); break; }
          case 'C': { float a = n(), b = n(), c = n(), d2 = n(), e = n(), f = n(); p.cubicTo(a * k, b * k, c * k, d2 * k, e * k, f * k); cx = e; cy = f; break; }
          case 'c': { float a = cx + n(), b = cy + n(), c = cx + n(), d2 = cy + n(), e = cx + n(), f = cy + n(); p.cubicTo(a * k, b * k, c * k, d2 * k, e * k, f * k); cx = e; cy = f; break; }
          case 'Q': { float a = n(), b = n(), c2 = n(), d2 = n(); p.quadTo(a * k, b * k, c2 * k, d2 * k); cx = c2; cy = d2; break; }
          case 'q': { float a = cx + n(), b = cy + n(), c2 = cx + n(), d2 = cy + n(); p.quadTo(a * k, b * k, c2 * k, d2 * k); cx = c2; cy = d2; break; }
          case 'A': case 'a': { arc(cmd == 'a'); break; }
          case 'Z': case 'z': { p.close(); cx = sx; cy = sy; break; }
          default: { i++; break; }
        }
      }
    }
    private void arc(boolean rel) {
      float rx = n(), ry = n(), rot = n(), fa = n(), fs = n(), x = n(), y = n();
      if (rel) { x = cx + x; y = cy + y; }
      double phi = Math.toRadians(rot);
      double cos = Math.cos(phi), sin = Math.sin(phi);
      double dx2 = (cx - x) / 2.0, dy2 = (cy - y) / 2.0;
      double x1p = cos * dx2 + sin * dy2;
      double y1p = -sin * dx2 + cos * dy2;
      double rxs = rx, rys = ry;
      if (rxs == 0 || rys == 0) { p.lineTo(x * k, y * k); cx = x; cy = y; return; }
      double lam = (x1p * x1p) / (rxs * rxs) + (y1p * y1p) / (rys * rys);
      if (lam > 1) { double sq = Math.sqrt(lam); rxs *= sq; rys *= sq; }
      double sign = (fa != fs) ? 1 : -1;
      double num = rxs * rxs * rys * rys - rxs * rxs * y1p * y1p - rys * rys * x1p * x1p;
      double den = rxs * rxs * y1p * y1p + rys * rys * x1p * x1p;
      double co = sign * Math.sqrt(Math.max(0, num / (den == 0 ? 1 : den)));
      double cxp = co * rxs * y1p / rys, cyp = -co * rys * x1p / rxs;
      double ccx = cos * cxp - sin * cyp + (cx + x) / 2.0;
      double ccy = sin * cxp + cos * cyp + (cy + y) / 2.0;
      double ux = (x1p - cxp) / rxs, uy = (y1p - cyp) / rys;
      double vx = (-x1p - cxp) / rxs, vy = (-y1p - cyp) / rys;
      double t1 = Math.toDegrees(Math.atan2(uy, ux));
      double dt = Math.toDegrees(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy));
      if (fs == 0 && dt > 0) dt -= 360;
      if (fs == 1 && dt < 0) dt += 360;
      RectF oval = new RectF((float) ((ccx - rxs) * k), (float) ((ccy - rys) * k), (float) ((ccx + rxs) * k), (float) ((ccy + rys) * k));
      p.arcTo(oval, (float) t1, (float) dt, false);
      cx = x; cy = y;
    }
    private void skip() {
      while (i < s.length()) {
        char ch = s.charAt(i);
        if (ch == ',' || ch == ' ' || ch == '\n' || ch == '\t' || ch == '\r') i++;
        else break;
      }
    }
    private float n() {
      skip();
      int st = i;
      if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
      while (i < s.length()) {
        char ch = s.charAt(i);
        if ((ch >= '0' && ch <= '9') || ch == '.') i++;
        else if ((ch == '-' || ch == '+') && (s.charAt(i - 1) == 'e' || s.charAt(i - 1) == 'E')) i++;
        else break;
      }
      try { return Float.parseFloat(s.substring(st, i)); } catch (Throwable t) { return 0; }
    }
  }

  public static final String P_HEART = "M12 20.9 3.6 12.5a5.2 5.2 0 0 1 7.4-7.3l1 1 1-1a5.2 5.2 0 0 1 7.4 7.3z";
  public static final String P_MIC = "M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3zM19 10v2a7 7 0 0 1-14 0v-2M12 19v3";
  public static final String P_PLUS = "M5 12h14M12 5v14";
  public static final String P_SEND = "M22 2 11 13M22 2 15 22 11 13 2 9z";
  public static final String P_BACK = "m9 18 6-6-6-6";
  public static final String P_X = "M18 6 6 18M6 6l12 12";
  public static final String P_DOTS = "M12 12h.01M19 12h.01M5 12h.01";
  public static final String P_HEARTLINE = P_HEART;
  public static final String P_BELL = "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0";
  public static final String P_USER = "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2M12 3a4 4 0 1 0 0 8 4 4 0 0 0 0-8";
  public static final String P_MSG = "M7.9 20A9 9 0 1 0 4 16.1L2 22z";
  public static final String P_PLAY = "m6 3 14 9-14 9z";
  public static final String P_PAUSE = "M8 4v16M16 4v16";
  public static final String P_CHECK = "M20 6 9 17l-5-5";
  public static final String P_CLOCK = "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM12 7v5l3 2";
  public static final String P_CAL = "M8 2v4M16 2v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z";
  public static final String P_IMAGE = "M3 5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM8.5 9.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3zM21 15l-5-5L5 21";
  public static final String P_MUSIC = "M9 18V5l12-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM21 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z";
  public static final String P_GIFT = "M20 12v10H4V12M2 7h20v5H2zM12 22V7M12 7H7.5a2.5 2.5 0 0 1 0-5C11 2 12 7 12 7zM12 7h4.5a2.5 2.5 0 0 0 0-5C13 2 12 7 12 7z";
  public static final String P_GEAR = "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.6 1.6 0 0 0-2.7 1.1V21a2 2 0 1 1-4 0v-.1a1.6 1.6 0 0 0-2.7-1.1l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1A1.6 1.6 0 0 0 3 15H3a2 2 0 1 1 0-4h.1a1.6 1.6 0 0 0 1.1-2.7l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1A1.6 1.6 0 0 0 9 4.6V4a2 2 0 1 1 4 0v.1a1.6 1.6 0 0 0 2.7 1.1l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0 1.1 2.7H21a2 2 0 1 1 0 4h-.1a1.6 1.6 0 0 0-1.5 1z";

  /** stroked lucide-style icon */
  public static class Icon extends View {
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path p; private String d; private int color; private float sizeDp; private boolean fill;
    public Icon(Context c, String d, float sizeDp, int color) { this(c, d, sizeDp, color, false); }
    public Icon(Context c, String d, float sizeDp, int color, boolean fill) {
      super(c);
      this.d = d; this.color = color; this.sizeDp = sizeDp; this.fill = fill;
      pt.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
      pt.setStrokeCap(Paint.Cap.ROUND);
      pt.setStrokeJoin(Paint.Join.ROUND);
      pt.setColor(color);
      setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    }
    public void tint(int c) { color = c; pt.setColor(c); invalidate(); }
    protected void onMeasure(int w, int h) {
      int s = dp(getContext(), sizeDp);
      setMeasuredDimension(s, s);
    }

    public void size(float dp2) { sizeDp = dp2; requestLayout(); }
    protected void onDraw(Canvas cv) {
      int s = getWidth();
      float k = s / 24f;
      if (p == null) p = path(d, k);
      pt.setStrokeWidth(Math.max(1.5f, s * (fill ? 0.04f : 0.083f)));
      cv.save();
      cv.translate(0, 0);
      cv.drawPath(p, pt);
      cv.restore();
    }
  }

  /** the logo heart, gradient filled, tilted 14 degrees. The only heart in the product. */
  public static class Heart extends View {
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path p; private float tilt = 14f; private boolean solid = true; private boolean grad = true;
    public Heart(Context c) { super(c); pt.setStyle(Paint.Style.FILL); }
    public Heart solid(boolean s) { solid = s; pt.setStyle(s ? Paint.Style.FILL : Paint.Style.STROKE); return this; }
    public Heart tilt(float t) { tilt = t; invalidate(); return this; }
    public Heart color(int c) { grad = false; pt.setShader(null); pt.setColor(c); invalidate(); return this; }
    protected void onMeasure(int w, int h) {
      int s = Math.min(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
      if (s <= 0) s = dp(getContext(), 24);
      setMeasuredDimension(s, s);
    }
    protected void onDraw(Canvas cv) {
      int s = getWidth(), hh = getHeight();
      float k = Math.min(s, hh) / 24f;
      if (p == null) p = path(P_HEART, k);
      if (grad && pt.getShader() == null) {
        pt.setShader(new LinearGradient(0, 0, s, hh, new int[]{MID, PRIMARY, DEEP}, null, Shader.TileMode.CLAMP));
      }
      pt.setStrokeWidth(Math.max(1.5f, s * 0.09f));
      cv.save();
      cv.rotate(tilt, s / 2f, hh / 2f);
      cv.drawPath(p, pt);
      cv.restore();
    }
  }

  /** the assistant presence: heart in a lavender disc, four states */
  public static class Presence extends View {
    public static final int SILENT = 0, LISTEN = 1, THINK = 2, SPEAK = 3;
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path heart;
    private int state = SILENT;
    private float t = 0f;
    private ValueAnimator anim;
    private final float[] bars = new float[7];

    public Presence(Context c) {
      super(c);
      disc.setColor(L100);
      halo.setColor(HALO);
      bar.setShader(new LinearGradient(0, 0, 0, dp(c, 26), LIGHT, DEEP, Shader.TileMode.CLAMP));
      for (int i = 0; i < bars.length; i++) bars[i] = 0.2f;
    }

    public void state(int s) {
      state = s;
      if (anim == null) {
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1200);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
          public void onAnimationUpdate(ValueAnimator a) {
            t = ((Float) a.getAnimatedValue()).floatValue();
            invalidate();
          }
        });
        anim.start();
      }
    }

    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      float cx = w / 2f, cy = h / 2f;
      float R = Math.min(w, h) / 2f;
      float pulse = (float) (0.5 + 0.5 * Math.sin(t * Math.PI * 2));
      float breathe = 0.97f + 0.06f * pulse;

      // halo
      if (state == SPEAK) {
        float g = 1f + 0.62f * pulse;
        halo.setAlpha((int) (90 * (1 - pulse)));
        cv.drawCircle(cx, cy, R * 0.72f * g, halo);
        halo.setAlpha(255);
      } else {
        halo.setAlpha(255);
        cv.drawCircle(cx, cy, R * 0.92f, halo);
      }
      // disc
      float ds = state == LISTEN ? 0.62f : 0.62f * breathe;
      cv.drawCircle(cx, cy, R * ds, disc);

      // heart
      float hs = R * (state == LISTEN ? 0.40f : 0.42f);
      if (heart == null) heart = path(P_HEART, 1f);
      float k = hs / 12f;
      cv.save();
      cv.translate(cx, cy);
      float tilt = state == THINK ? -6f : 14f;
      float sc = state == SPEAK ? 1f + 0.06f * pulse : 1f;
      cv.rotate(tilt);
      cv.scale(sc * k, sc * k);
      cv.translate(-12f, -12f);
      Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
      hp.setShader(new LinearGradient(0, 0, 24 * k, 24 * k, new int[]{MID, PRIMARY, DEEP}, null, Shader.TileMode.CLAMP));
      cv.drawPath(heart, hp);
      cv.restore();

      // waveform under the disc while listening
      if (state == LISTEN) {
        float bw = dp(getContext(), 4), gap = dp(getContext(), 4);
        float total = bars.length * bw + (bars.length - 1) * gap;
        float x0 = cx - total / 2f;
        float baseY = cy + R * 0.66f;
        for (int i = 0; i < bars.length; i++) {
          float ph = (float) (0.5 + 0.5 * Math.sin((t * 2 * Math.PI) + i * 0.9));
          float hgt = dp(getContext(), 5) + dp(getContext(), 14) * ph;
          RectF r = new RectF(x0 + i * (bw + gap), baseY - hgt, x0 + i * (bw + gap) + bw, baseY);
          cv.drawRoundRect(r, dp(getContext(), 2), dp(getContext(), 2), bar);
        }
      }
      // thinking dots orbiting
      if (state == THINK) {
        Paint dp2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        dp2.setColor(LIGHT);
        for (int i = 0; i < 3; i++) {
          double a = t * 2 * Math.PI + i * (2 * Math.PI / 3);
          float rr = R * 0.78f;
          cv.drawCircle(cx + (float) Math.cos(a) * rr, cy + (float) Math.sin(a) * rr, dp(getContext(), 3), dp2);
        }
      }
    }
  }


  /** three progress segments, drawn right-to-left so the order is the same on every device */
  public static class Segments extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int count = 3, active = 0;
    public Segments(Context c) { super(c); }
    public void set(int count, int active) { this.count = count; this.active = active; invalidate(); }
    protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), dp(getContext(), 3)); }
    protected void onDraw(Canvas cv) {
      float h = getHeight();
      float gap = dp(getContext(), 6);
      float each = (getWidth() - gap * (count - 1)) / count;
      for (int i = 0; i < count; i++) {
        p.setColor(i == active ? DEEP : L200);
        float right = getWidth() - i * (each + gap);
        cv.drawRoundRect(new RectF(right - each, 0, right, h), h / 2f, h / 2f, p);
      }
    }
  }

  public static View markTile(Context c, int sizeDp) {
    android.widget.ImageView iv = new android.widget.ImageView(c);
    try {
      int id = c.getResources().getIdentifier("mark", "drawable", c.getPackageName());
      if (id == 0) id = c.getResources().getIdentifier("ic_launcher", "mipmap", c.getPackageName());
      if (id != 0) iv.setImageResource(id);
    } catch (Throwable t) { }
    iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
    iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
    return iv;
  }
  private Kit() {}
}
