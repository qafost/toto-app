package com.toto.core;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;

public final class U {
  // lavender ramp
  public static final int DEEP    = 0xFF4B2FD6;
  public static final int PRIMARY = 0xFF7C5CFF;
  public static final int LIGHT   = 0xFFA98BFF;
  public static final int MID     = 0xFF8F6BFF;
  // lavender-tinted neutrals
  public static final int SOFT    = 0xFFEFE9FF;
  public static final int PAPER   = 0xFFF4F0FF;
  public static final int CARD    = 0xFFFFFFFF;
  public static final int INK     = 0xFF171233;
  public static final int MUTED   = 0xFF5B5478;
  public static final int LINE    = 0xFFE7E1FF;
  public static final int SURFACE = 0xFFF6F1FF;
  public static final int BORDER  = 0xFFEDE8F9;
  public static final int PAGE_TOP = 0xFFFCFAFF;
  public static final int PAGE_BOTTOM = 0xFFF8F4FF;
  public static final int INK2 = 0xFF5B5478;
  public static final int INK3 = 0xFF8E87A8;
  public static final int INK4 = 0xFF8B84A6;
  public static final int HAIR = 0xFFEDE8F9;
  public static final int HAIR2 = 0xFFE9E1FA;
  public static final int ACCENT_ICON = 0xFF6A47EE;
  public static final int ACCENT_BTN = 0xFF3F22B8;
  public static final int PILL_TEXT = 0xFF5B3DD8;
  public static final int CARD62 = 0x9EFFFFFF;
  public static final int BOX74 = 0xBDFFFFFF;
  public static final int TILE66 = 0xA8FFFFFF;
  public static final int NAV88 = 0xE0FFFFFF;
  public static final int BTN_SOFT = 0xFFEFE9FF;
  public static final int PILL_BG = 0xFFF4EFFF;
  public static final int CHIP_BG = 0xFFF8F4FF;

  private static final HashMap<Integer, Typeface> fonts = new HashMap<Integer, Typeface>();

  public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

  // Uthmani Naskh is the app face; it runs small and light, so sizes are scaled up
  public static final float FONT_SCALE = 1.0f;
  private static Typeface uthman;

  public static Typeface base(Context c) {
    if (uthman == null) {
      Typeface t = null;
      try { t = Typeface.createFromAsset(c.getAssets(), "fonts/uthman.otf"); } catch (Throwable e) { }
      if (t == null) {
        try {
          java.io.File f = new java.io.File(c.getFilesDir(), "uthman.otf");
          if (!f.exists() || f.length() < 20000) {
            java.io.InputStream in = c.getAssets().open("fonts/uthman.otf");
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close(); out.close();
          }
          t = Typeface.createFromFile(f);
        } catch (Throwable e) { }
      }
      uthman = (t == null) ? Typeface.DEFAULT : t;
    }
    return uthman;
  }

  public static String appVer(Context c) {
    try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
    catch (Throwable t) { return Cfg.APP_VERSION; }
  }

  public static int appCode(Context c) {
    try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; }
    catch (Throwable t) { return Cfg.APP_VERSION_CODE; }
  }

  public static boolean fontOk(Context c) {
    try { return !base(c).equals(Typeface.DEFAULT); } catch (Throwable t) { return false; }
  }

  public static Typeface font(Context c, int w) {
    Integer k = Integer.valueOf(w);
    Typeface t = fonts.get(k);
    if (t == null) {
      Typeface b = base(c);
      try {
        t = w >= 600 ? Typeface.create(b, Typeface.BOLD) : b;
      } catch (Throwable e) { t = b; }
      fonts.put(k, t);
    }
    return t;
  }

  public static GradientDrawable bg(int color, float radius, Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(c, radius));
    return d;
  }

  public static GradientDrawable grad(int c1, int c2, float radius, android.graphics.drawable.GradientDrawable.Orientation o, Context c) {
    GradientDrawable d = new GradientDrawable(o, new int[]{c1, c2});
    d.setCornerRadius(dp(c, radius));
    return d;
  }

  public static GradientDrawable grad(int c1, int c2, float radius, Context c) {
    return grad(c1, c2, radius, GradientDrawable.Orientation.TL_BR, c);
  }

  public static GradientDrawable pageBg(Context c) {
    return grad(PAGE_TOP, PAGE_BOTTOM, 0, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, c);
  }

  public static GradientDrawable surface(int color, float radius, Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(c, radius));
    d.setStroke(Math.max(1, dp(c, 1)), HAIR);
    return d;
  }

  public static GradientDrawable navBg(Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(NAV88);
    float r = dp(c, 15);
    d.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
    return d;
  }

  public static void shadow(View v) {
    try {
      v.setElevation(dp(v.getContext(), 10));
      if (android.os.Build.VERSION.SDK_INT >= 28) {
        v.setOutlineSpotShadowColor(0x1A3C2096);
        v.setOutlineAmbientShadowColor(0x1A3C2096);
      }
    } catch (Throwable t) { }
  }

  public static GradientDrawable pillBg(Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(PILL_BG);
    d.setCornerRadius(dp(c, 5));
    return d;
  }

  public static GradientDrawable btnBg(Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(BTN_SOFT);
    d.setCornerRadius(dp(c, 9));
    return d;
  }

  public static TextView softButton(Context c, String label, final Runnable onClick) {
    TextView t = text(c, label, 15.5f, DEEP, 700);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(c, 18), dp(c, 6), dp(c, 18), dp(c, 6));
    GradientDrawable shape = new GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFF4EEFF, 0xFFEDE4FF});
    shape.setCornerRadius(dp(c, 12));
    shape.setStroke(Math.max(1, dp(c, 1)), 0xFFD9CDFF);
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000), shape, null));
    t.setClickable(true);
    if (onClick != null) t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
    return t;
  }

  public static GradientDrawable cardBg(float radius, Context c) {
    return grad(0xFFFFFFFF, 0xFFF9F6FF, radius, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, c);
  }

  public static GradientDrawable gradSoft(float radius, Context c) {
    return grad(0xFFF7F3FF, 0xFFEDE6FF, radius, GradientDrawable.Orientation.TOP_BOTTOM, c);
  }

  public static GradientDrawable bgStroke(int color, int strokeColor, float radius, int strokeW, Context c) {
    GradientDrawable d = bg(color, radius, c);
    d.setStroke(Math.max(1, dp(c, strokeW)), strokeColor);
    return d;
  }

  private static Typeface latinFor(Context c, int weight) {
    try {
      return Typeface.createFromAsset(c.getAssets(), weight >= 600 ? "fonts/alex700.ttf" : "fonts/alex400.ttf");
    } catch (Throwable t) { return Typeface.DEFAULT; }
  }

  /** Western digits everywhere: fold Arabic-Indic digits to ASCII and draw digit runs in the Latin face. */
  public static CharSequence digits(Context c, String s, int weight) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (ch >= 0x0660 && ch <= 0x0669) ch = (char) ('0' + (ch - 0x0660));
      else if (ch >= 0x06F0 && ch <= 0x06F9) ch = (char) ('0' + (ch - 0x06F0));
      b.append(ch);
    }
    SpannableString sp = new SpannableString(b.toString());
    final Typeface lt = latinFor(c, weight);
    int i = 0;
    while (i < sp.length()) {
      if (Character.isDigit(sp.charAt(i))) {
        int j = i;
        while (j < sp.length() && Character.isDigit(sp.charAt(j))) j++;
        sp.setSpan(new MetricAffectingSpan() {
          public void updateDrawState(TextPaint tp) { tp.setTypeface(lt); }
          public void updateMeasureState(TextPaint tp) { tp.setTypeface(lt); }
        }, i, j, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        i = j;
      } else i++;
    }
    return sp;
  }

  public static TextView text(Context c, String s, float sizeSp, int color, int weight) {
    TextView t = new TextView(c);
    t.setText(digits(c, s, weight));
    t.setTextSize(sizeSp * FONT_SCALE);
    t.setTextColor(color);
    t.setTypeface(font(c, weight));
    t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    t.setIncludeFontPadding(false);
    t.setLineSpacing(0, 1.12f);
    t.setPadding(0, 0, 0, Math.max(1, Math.round(sizeSp * FONT_SCALE * dp(c, 1) * 0.22f)));
    t.setHorizontallyScrolling(false);
    return t;
  }

  public static LinearLayout row(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.HORIZONTAL);
    l.setGravity(Gravity.CENTER_VERTICAL);
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    return l;
  }

  public static LinearLayout col(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    return l;
  }

  public static View space(Context c, int h) {
    View v = new View(c);
    v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, h)));
    return v;
  }

  public static View stretch(Context c, int h) {
    View v = new View(c);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, h));
    v.setLayoutParams(p);
    return v;
  }

  public static ImageView icon(Context c, int res, int color, float sizeDp) {
    ImageView v = new ImageView(c);
    v.setImageResource(res);
    v.setColorFilter(color);
    int px = Math.round(sizeDp * c.getResources().getDisplayMetrics().density);
    v.setLayoutParams(new LinearLayout.LayoutParams(px, px));
    return v;
  }

  public static ImageView icon(Context c, int res, int color, int sizeDp) {
    ImageView v = new ImageView(c);
    v.setImageResource(res);
    v.setColorFilter(color);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp));
    v.setLayoutParams(p);
    return v;
  }

  public static LinearLayout card(Context c, int color, float radius) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(bg(color, radius, c));
    return l;
  }

  public static void pad(View v, int l, int t, int r, int b) {
    v.setPadding(dp(v.getContext(), l), dp(v.getContext(), t), dp(v.getContext(), r), dp(v.getContext(), b));
  }

  public static LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  public static LinearLayout.LayoutParams lpw(float weight) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
    return p;
  }

  public static LinearLayout.LayoutParams lpm(Context c, int wDp, int hDp) {
    return new LinearLayout.LayoutParams(wDp < 0 ? wDp : dp(c, wDp), hDp < 0 ? hDp : dp(c, hDp));
  }

  public static TextView button(Context c, String label, int bgColor, int fgColor, final Runnable onClick) {
    TextView t = text(c, label, 15.5f, fgColor, 700);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
    GradientDrawable shape = bg(bgColor, 16, c);
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), shape, null));
    t.setClickable(true);
    if (onClick != null) {
      t.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { onClick.run(); }
      });
    }
    return t;
  }

  public static TextView heading(Context c, String label, float maxSp, int color) {
    TextView t = text(c, label, maxSp, color, 700);
    t.setGravity(Gravity.RIGHT);
    t.setMaxLines(2);
    if (Build.VERSION.SDK_INT >= 26) {
      t.setAutoSizeTextTypeUniformWithConfiguration((int) (maxSp * 0.55f), (int) maxSp, 1, android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
    }
    return t;
  }

  public static TextView gradButton(Context c, String label, final Runnable onClick) {
    TextView t = text(c, label, 15.5f, 0xFFFFFFFF, 700);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
    GradientDrawable shape = grad(DEEP, PRIMARY, 16, GradientDrawable.Orientation.LEFT_RIGHT, c);
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null));
    t.setClickable(true);
    if (onClick != null) {
      t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
    }
    return t;
  }

  public static TextView pill(Context c, String label, int bgColor, int fgColor) {
    TextView t = text(c, label, 11.5f, fgColor, 600);
    t.setGravity(Gravity.CENTER);
    t.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
    t.setBackground(bg(bgColor, 100, c));
    return t;
  }

  public static LinearLayout.LayoutParams wrap() {
    return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
  }


  public static View crashView(final Context c, Throwable t) {
    LinearLayout l = col(c);
    l.setBackgroundColor(PAPER);
    l.setPadding(dp(c, 24), dp(c, 60), dp(c, 24), dp(c, 24));
    TextView t1 = text(c, "حصلت مشكلة والتطبيق مش قادر يفتح", 17f, INK, 700);
    t1.setGravity(Gravity.CENTER);
    l.addView(t1);
    TextView t2 = text(c, "ابعت الرسالة دي لمحمد:", 12.5f, MUTED, 500);
    t2.setGravity(Gravity.CENTER);
    l.addView(t2);
    TextView t3 = text(c, String.valueOf(t), 11f, MUTED, 400);
    t3.setGravity(Gravity.CENTER);
    t3.setPadding(0, dp(c, 12), 0, 0);
    l.addView(t3);
    TextView again = button(c, "حاول تاني", PRIMARY, CARD, new Runnable() {
      public void run() {
        try {
          android.content.Intent i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
          i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
          c.startActivity(i);
        } catch (Throwable x) { }
      }
    });
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    lp.topMargin = dp(c, 18);
    l.addView(again, lp);
    return l;
  }

  public static class Wash extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.LinearGradient base;
    private final android.graphics.RadialGradient[] glows = new android.graphics.RadialGradient[3];
    private final float[] gx = {0.94f, -0.04f, 0.50f};
    private final float[] gy = {-0.08f, 0.22f, 1.08f};
    private final float[] gr = {0.82f, 0.65f, 0.70f};
    private final int[] gc = {0x297C5CFF, 0x21A98BFF, 0x177C5CFF};
    private int w, h;

    public Wash(Context c) {
      super(c);
      base = new android.graphics.LinearGradient(0, 0, 0, 1, new int[]{0xFFFCFAFF, 0xFFFBF8FF, 0xFFF8F4FF}, new float[]{0f, 0.52f, 1f}, android.graphics.Shader.TileMode.CLAMP);
    }

    protected void onSizeChanged(int nw, int nh, int ow, int oh) {
      w = nw; h = nh;
      android.graphics.Matrix m = new android.graphics.Matrix();
      m.setScale(1f, nh);
      base.setLocalMatrix(m);
      float scale = Math.max(nw, nh);
      for (int i = 0; i < 3; i++) {
        glows[i] = new android.graphics.RadialGradient(gx[i] * nw, gy[i] * nh, gr[i] * scale, gc[i], 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP);
      }
    }

    protected void onDraw(Canvas cv) {
      if (w == 0) return;
      p.setShader(base);
      cv.drawRect(0, 0, w, h, p);
      for (int i = 0; i < 3; i++) {
        if (glows[i] == null) continue;
        p.setShader(glows[i]);
        cv.drawRect(0, 0, w, h, p);
      }
      p.setShader(null);
    }
  }

  public static class Hearts extends View {
    private static final float[][] H = {
      {10,40,56.7f,-14,.11f,0},{301.7f,31.7f,70,16,.09f,0},{215,35,20.7f,8,.17f,1},{83.3f,78.3f,18,-20,.15f,0},
      {253.3f,85,28,-10,.12f,0},{20,110,15.3f,24,.18f,1},{156.7f,132.7f,13.3f,0,.13f,0},{333.3f,100,36.7f,12,.08f,2},
      {293.3f,131.7f,19.3f,18,.15f,1},{50,140,24,-8,.10f,0},{110,325,18.7f,-16,.13f,0},{233.3f,320,15.3f,10,.18f,1},
      {320,336.7f,30,-6,.10f,0},{20,338.3f,17.3f,14,.14f,0},{83.3f,496.7f,21.3f,-12,.12f,0},{186.7f,501.7f,14,20,.18f,1},
      {293.3f,490,40,-18,.08f,2},{336.7f,520,19.3f,8,.13f,0},{40,506.7f,14.7f,16,.15f,1},{140,633.3f,19.3f,-14,.12f,0},
      {240,628.3f,13.3f,22,.18f,1},{316.7f,643.3f,28.7f,6,.09f,0},{66.7f,648.3f,15.3f,-6,.14f,0},{206.7f,705,14.7f,12,.14f,0},
      {100,716.7f,11.3f,-18,.18f,1},{290,706.7f,23.3f,-4,.10f,0}
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heart = new Path();
    private final float intensity;
    private android.animation.ValueAnimator anim;
    private float t = 0f;
    private float scrollY = 0f;

    public Hearts(Context c) { this(c, 1f); }

    public Hearts(Context c, float intensity) {
      super(c);
      this.intensity = intensity;
      heart.moveTo(6.5f, 16.5f);
      heart.cubicTo(6.5f, 16.5f, 0f, 11.2f, 0f, 5.9f);
      heart.cubicTo(0f, 2.6f, 2.6f, 0f, 5.2f, 0f);
      heart.cubicTo(6.1f, 0f, 6.5f, 0.7f, 6.5f, 1.4f);
      heart.cubicTo(6.5f, 0.7f, 6.9f, 0f, 7.8f, 0f);
      heart.cubicTo(10.4f, 0f, 13f, 2.6f, 13f, 5.9f);
      heart.cubicTo(13f, 11.2f, 6.5f, 16.5f, 6.5f, 16.5f);
      heart.close();
      start();
    }

    public void setScroll(float y) { scrollY = y; invalidate(); }

    public void start() {
      if (anim != null) return;
      anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(24000);
      anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
      anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(android.animation.ValueAnimator a) {
          t = ((Float) a.getAnimatedValue()).floatValue();
          invalidate();
        }
      });
      anim.start();
    }

    protected void onDetachedFromWindow() {
      if (anim != null) { anim.cancel(); anim = null; }
      super.onDetachedFromWindow();
    }

    protected void onDraw(Canvas cv) {
      if (getWidth() == 0) return;
      float d = getResources().getDisplayMetrics().density;
      for (int i = 0; i < H.length; i++) {
        float base = H[i][2];
        float ns = base >= 50f ? base * 0.80f : (base >= 26f ? 24f : Math.max(11f, base * 0.80f));
        float size = ns * d;
        float x = H[i][0] * d;
        float y = H[i][1] * d - scrollY * 0.15f;
        float phase = (t + i * 0.137f) % 1f;
        float wob = (float) Math.sin(phase * Math.PI * 2);
        x -= 3.3f * d * wob;
        y -= 7.3f * d * wob;
        int alpha = (int) (Math.min(0.15f, H[i][4]) * intensity * 255f);
        if (alpha <= 1) continue;
        int kind = (int) H[i][5];
        paint.reset();
        paint.setAntiAlias(true);
        cv.save();
        cv.translate(x - size / 2f, y - size / 2f);
        cv.rotate(H[i][3], size / 2f, size / 2f);
        cv.scale((size / 13f) * 1.22f, (size / 13f) * 0.96f);
        if (kind == 1) {
          paint.setStyle(Paint.Style.STROKE);
          paint.setStrokeWidth(1.2f * d / (size / 13f));
          paint.setStrokeJoin(Paint.Join.ROUND);
          paint.setStrokeCap(Paint.Cap.ROUND);
          paint.setColor(0xFFA98BFF);
          paint.setAlpha(alpha);
        } else if (kind == 2) {
          paint.setStyle(Paint.Style.FILL);
          paint.setColor(0xFFB9A3F7);
          paint.setAlpha(alpha);
          paint.setMaskFilter(new android.graphics.BlurMaskFilter(1.1f * d, android.graphics.BlurMaskFilter.Blur.NORMAL));
        } else {
          paint.setStyle(Paint.Style.FILL);
          paint.setShader(null);
          paint.setColor(0xFFC4B0FA);
          paint.setAlpha((int) Math.min(120f, alpha * 2.2f));
        }
        cv.drawPath(heart, paint);
        cv.restore();
      }
      paint.reset();
    }
  }

  public static class Bar extends View {
    private float frac = 0f;
    public Bar(Context c) { super(c); }
    public void setFrac(float f) { frac = Math.max(0f, Math.min(1f, f)); invalidate(); }
    protected void onDraw(Canvas cv) {
      float h = getHeight();
      float r = h / 2f;
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setColor(LINE);
      cv.drawRoundRect(0, 0, getWidth(), h, r, r, p);
      float w = getWidth() * frac;
      if (w > h) {
        p.setShader(new android.graphics.LinearGradient(getWidth() - w, 0, getWidth(), 0, DEEP, LIGHT, android.graphics.Shader.TileMode.CLAMP));
        cv.drawRoundRect(getWidth() - w, 0, getWidth(), h, r, r, p);
        p.setShader(null);
      }
    }
  }
  private U() {}
}
