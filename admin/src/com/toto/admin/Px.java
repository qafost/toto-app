package com.toto.admin;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Pixel-faithful primitives for the approved home screen (toto-pixel-spec).
 * All geometry is given in dp and converted with the display density, so the same
 * numbers land on 1080x2340 at 3x and on any phone at its own density.
 */
public final class Px {

  /** display density, captured from the first Context the layout sees */
  public static float DENSITY = 3f;

  // ---------- faces ----------
  private static Typeface uth, a4, a5, a6, a7;

  public static Typeface uth(Context c) {
    if (uth == null) uth = com.toto.core.U.base(c);
    return uth;
  }

  public static Typeface alex(Context c, int w) {
    try {
      if (w >= 700) { if (a7 == null) a7 = Typeface.createFromAsset(c.getAssets(), "fonts/alex700.ttf"); return a7; }
      if (w >= 600) { if (a6 == null) a6 = Typeface.createFromAsset(c.getAssets(), "fonts/alex600.ttf"); return a6; }
      if (w >= 500) { if (a5 == null) a5 = Typeface.createFromAsset(c.getAssets(), "fonts/alex500.ttf"); return a5; }
      if (a4 == null) a4 = Typeface.createFromAsset(c.getAssets(), "fonts/alex400.ttf");
      return a4;
    } catch (Throwable t) {
      return Typeface.DEFAULT;
    }
  }

  // ---------- text ----------
  public static TextView text(Context c, String s, float sp, int color, Typeface face, int gravity) {
    return text(c, s, sp, color, face, gravity, 0f);
  }

  public static TextView text(Context c, String s, float sp, int color, Typeface face, int gravity, float letterSpacing) {
    TextView v = new TextView(c);
    v.setText(s);
    v.setTextSize(sp);
    v.setTextColor(color);
    v.setTypeface(face);
    v.setIncludeFontPadding(false);
    v.setLineSpacing(0f, 1f);
    v.setPadding(0, 0, 0, 0);
    v.setGravity(gravity | Gravity.CENTER_VERTICAL);
    v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    v.setMaxLines(2);
    if (letterSpacing != 0f) v.setLetterSpacing(letterSpacing);
    return v;
  }

  // ---------- absolute layout ----------
  public static class Abs extends ViewGroup {
    private final ArrayList<float[]> geo = new ArrayList<float[]>();
    private final float heightDp;

    public Abs(Context c, float heightDp) {
      super(c);
      DENSITY = c.getResources().getDisplayMetrics().density;
      this.heightDp = heightDp;
      setClipChildren(false);
      setClipToPadding(false);
      setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    }

    public void put(View v, float xDp, float yDp, float wDp, float hDp) {
      float d = getResources().getDisplayMetrics().density;
      geo.add(new float[]{xDp * d, yDp * d, wDp * d, hDp * d});
      addView(v);
    }

    public void put(View v, float xDp, float yDp, float wDp, float hDp, float shadowDp) {
      put(v, xDp, yDp, wDp, hDp);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
      int w = MeasureSpec.getSize(wSpec);
      for (int i = 0; i < getChildCount(); i++) {
        float[] g = geo.get(i);
        getChildAt(i).measure(
            MeasureSpec.makeMeasureSpec((int) Math.ceil(g[2]), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((int) Math.ceil(g[3]), MeasureSpec.EXACTLY));
      }
      int h = (int) Math.ceil(heightDp * getResources().getDisplayMetrics().density);
      setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      for (int i = 0; i < getChildCount(); i++) {
        View c = getChildAt(i);
        float[] g = geo.get(i);
        int x = Math.round(g[0]), y = Math.round(g[1]);
        c.layout(x, y, x + (int) Math.ceil(g[2]), y + (int) Math.ceil(g[3]));
      }
    }
  }

  // ---------- card surface with measured shadow ----------
  public static class CardBg extends Drawable {
    private final float radiusDp, shadowAlpha, shadowSigmaDp, shadowDyDp, shadowInsetDp;
    private final int fill;
    private final int stroke;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public CardBg(int fill, int stroke, float radiusDp, float shadowAlpha, float shadowSigmaDp, float shadowDyDp, float shadowInsetDp) {
      this.fill = fill;
      this.stroke = stroke;
      this.radiusDp = radiusDp;
      this.shadowAlpha = shadowAlpha;
      this.shadowSigmaDp = shadowSigmaDp;
      this.shadowDyDp = shadowDyDp;
      this.shadowInsetDp = shadowInsetDp;
    }

    @Override public void draw(Canvas cv) {
      android.graphics.Rect b = getBounds();
      float d = DENSITY;
      float radius = radiusDp * d;
      RectF card = new RectF(b.left, b.top, b.right, b.bottom);
      if (shadowAlpha > 0f) {
        float spread = shadowSigmaDp * d * 2f;
        float dy = shadowDyDp * d;
        int steps = 30;
        double sum = 0;
        double[] wt = new double[steps + 1];
        for (int i = 1; i <= steps; i++) {
          double u = 1.0 - (double) i / steps;
          wt[i] = u * u;
          sum += wt[i];
        }
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path band = new Path();
        for (int i = steps; i >= 1; i--) {
          float k = spread * i / steps;
          float a = (float) (shadowAlpha * wt[i] / sum);
          sp.setColor(Color.argb(Math.max(1, Math.round(a * 255f)), 60, 32, 150));
          band.reset();
          band.setFillType(Path.FillType.EVEN_ODD);
          band.addRoundRect(card, radius, radius, Path.Direction.CW);
          RectF outer = new RectF(card.left - k, card.top + dy - k, card.right + k, card.bottom + dy + k);
          band.addRoundRect(outer, radius + k, radius + k, Path.Direction.CW);
          cv.drawPath(band, sp);
        }
      }
      p.reset();
      p.setStyle(Paint.Style.FILL);
      p.setShader(null);
      p.setColor(fill);
      cv.drawRoundRect(card, radius, radius, p);
      if (stroke != 0) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(stroke);
        RectF inner = new RectF(card.left + 0.5f, card.top + 0.5f, card.right - 0.5f, card.bottom - 0.5f);
        cv.drawRoundRect(inner, radius - 0.5f, radius - 0.5f, p);
      }
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
  }

  /** Soft shadow: shrink, offset down, falloff built from nested rounded rects (renders the same on every canvas). */
  public static final class Shadows {
    private static final HashMap<String, Bitmap> CACHE = new HashMap<String, Bitmap>();

    static Bitmap get(int w, int h, float radiusDp, float alpha, float sigmaDp, float dyDp, float insetDp, float density) {
      if (w <= 0 || h <= 0) return null;
      String key = w + "x" + h + "|" + radiusDp + "|" + alpha + "|" + sigmaDp + "|" + dyDp + "|" + insetDp + "|" + density;
      Bitmap b = CACHE.get(key);
      if (b != null) return b;
      float spread = sigmaDp * density * 2f;
      int pad = (int) Math.ceil(spread) + 4;
      try {
        b = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888);
      } catch (Throwable t) { return null; }
      Canvas cv = new Canvas(b);
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      float inset = insetDp * density;
      float dy = dyDp * density;
      float rad = Math.max(0f, radiusDp * density - inset);
      int steps = 14;
      double sum = 0;
      double[] wt = new double[steps + 1];
      for (int i = 1; i <= steps; i++) {
        double u = 1.0 - (double) i / steps;
        wt[i] = u * u;
        sum += wt[i];
      }
      for (int i = steps; i >= 1; i--) {
        float k = spread * i / (float) steps;
        float a = (float) (alpha * wt[i] / sum);
        p.setColor(Color.argb(Math.max(1, Math.round(a * 255f)), 60, 32, 150));
        RectF r = new RectF(pad + inset - k, pad + dy + inset - k, pad + w - inset + k, pad + dy + h - inset + k);
        cv.drawRoundRect(r, rad + k, rad + k, p);
      }
      Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
      cut.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
      RectF inner = new RectF(pad, pad, pad + w, pad + h);
      cv.drawRoundRect(inner, radiusDp * density, radiusDp * density, cut);
      CACHE.put(key, b);
      return b;
    }
  }

  // ---------- background wash ----------
  public static class Wash extends View {
    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint g1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint g2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint g3 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private boolean ready;

    public Wash(Context c) { super(c); }

    private void build(int w, int h) {
      base.setShader(new LinearGradient(0, 0, 0, h,
          new int[]{0xFFFCFAFF, 0xFFFBF8FF, 0xFFF8F4FF},
          new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
      // glow 1: centre (1015,-187) px at 1080 wide, radius 880 x 700, rgba(124,92,255,.16), fade 66%
      glow(g1, w, h, 1015f / 1080f, -187f / 2340f, 880f / 1080f, 700f / 2340f, 0x297C5CFF, 0.66f);
      // glow 2: centre (-43,515), 700 x 620, rgba(169,139,255,.13), fade 70%
      glow(g2, w, h, -43f / 1080f, 515f / 2340f, 700f / 1080f, 620f / 2340f, 0x21A98BFF, 0.70f);
      // glow 3: centre (540,2527), 760 x 560, rgba(124,92,255,.09), fade 72%
      glow(g3, w, h, 540f / 1080f, 2527f / 2340f, 760f / 1080f, 560f / 2340f, 0x177C5CFF, 0.72f);
      ready = true;
    }

    private void glow(Paint p, int w, int h, float cxF, float cyF, float rxF, float ryF, int color, float fade) {
      float cx = cxF * w, cy = cyF * h, rx = rxF * w, ry = ryF * h;
      RadialGradient rg = new RadialGradient(cx, cy, rx,
          new int[]{color, color & 0x00FFFFFF, 0x00000000},
          new float[]{0f, fade, 1f}, Shader.TileMode.CLAMP);
      Matrix mm = new Matrix();
      mm.setScale(1f, ry / rx, cx, cy);
      rg.setLocalMatrix(mm);
      p.setShader(rg);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { build(w, h); }

    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      if (!ready) build(w, h);
      cv.drawRect(0, 0, w, h, base);
      cv.drawRect(0, 0, w, h, g1);
      cv.drawRect(0, 0, w, h, g2);
      cv.drawRect(0, 0, w, h, g3);
    }
  }

  // ---------- hearts atmosphere ----------
  public static class Hearts extends View {
    // x, y (centre, px at 1080x2340), size px, rotation, opacity, kind
    private static final float[][] T = {
        {30, 120, 170, -14, .11f, 0}, {905, 95, 210, 16, .09f, 0}, {645, 105, 62, 8, .17f, 1},
        {250, 235, 54, -20, .15f, 0}, {760, 255, 84, -10, .12f, 0}, {60, 330, 46, 24, .18f, 1},
        {470, 398, 40, 0, .13f, 0}, {1000, 300, 110, 12, .08f, 2}, {880, 395, 58, 18, .15f, 1},
        {150, 420, 72, -8, .10f, 0}, {330, 975, 56, -16, .13f, 0}, {700, 960, 46, 10, .18f, 1},
        {960, 1010, 90, -6, .10f, 0}, {60, 1015, 52, 14, .14f, 0}, {250, 1490, 64, -12, .12f, 0},
        {560, 1505, 42, 20, .18f, 1}, {880, 1470, 120, -18, .08f, 2}, {1010, 1560, 58, 8, .13f, 0},
        {120, 1520, 44, 16, .15f, 1}, {420, 1900, 58, -14, .12f, 0}, {720, 1885, 40, 22, .18f, 1},
        {950, 1930, 86, 6, .09f, 0}, {200, 1945, 46, -6, .14f, 0}, {620, 2115, 44, 12, .14f, 0},
        {300, 2150, 34, -18, .18f, 1}, {870, 2120, 70, -4, .10f, 0}
    };
    private final Path heart = new Path();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final HashMap<String, Bitmap> blooms = new HashMap<String, Bitmap>();

    private float k = 1f;

    public Hearts(Context c) { this(c, 1f); }

    public Hearts(Context c, float intensity) {
      super(c);
      k = intensity;
      setClickable(false);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      heart.moveTo(0.5f, 0.98f);
      heart.cubicTo(0.06f, 0.63f, 0.00f, 0.27f, 0.23f, 0.11f);
      heart.cubicTo(0.39f, -0.01f, 0.50f, 0.10f, 0.50f, 0.22f);
      heart.cubicTo(0.50f, 0.10f, 0.61f, -0.01f, 0.77f, 0.11f);
      heart.cubicTo(1.00f, 0.27f, 0.94f, 0.63f, 0.50f, 0.98f);
      heart.close();
      line.setStyle(Paint.Style.STROKE);
      line.setStrokeCap(Paint.Cap.ROUND);
      line.setStrokeJoin(Paint.Join.ROUND);
      fill.setStyle(Paint.Style.FILL);
    }

    private Path heart(float size, float cx, float cy, float rot) {
      Path p = new Path();
      m.reset();
      m.postScale(size, size);
      m.postTranslate(cx - size / 2f, cy - size / 2f);
      m.postRotate(rot, cx, cy);
      Path src = new Path(heart);
      src.transform(m);
      p.addPath(src);
      return p;
    }

    @Override protected void onDraw(Canvas cv) {
      if (k <= 0f) return;
      int w = getWidth(), h = getHeight();
      float sx = w / 1080f, sy = h / 2340f;
      float d = getResources().getDisplayMetrics().density;
      for (float[] t : T) {
        float cx = t[0] * sx, cy = t[1] * sy, size = t[2] * sx;
        int kind = (int) t[5];
        float op = t[4] * k;
        Path p = heart(size, cx, cy, t[3]);
        if (kind == 0) {
          fill.setShader(new LinearGradient(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f,
              0xFFA98BFF, 0xFF6A47EE, Shader.TileMode.CLAMP));
          fill.setAlpha(Math.round(op * 0.8f * 255));
          cv.drawPath(p, fill);
        } else if (kind == 1) {
          line.setShader(null);
          line.setStrokeWidth(Math.max(1f, 1.5f * sx));
          line.setColor(0xFF7C5CFF);
          line.setAlpha(Math.round(op * 0.8f * 255));
          cv.drawPath(p, line);
        } else {
          Bitmap bm = bloom(size, op, d);
          if (bm != null) cv.drawBitmap(bm, cx - bm.getWidth() / 2f, cy - bm.getHeight() / 2f, null);
        }
      }
    }

    public void setIntensity(float v) { if (v != k) { k = v; invalidate(); } }

    private Bitmap bloom(float size, float op, float d) {
      String key = Math.round(size) + "|" + op;
      Bitmap b = blooms.get(key);
      if (b != null) return b;
      int pad = (int) Math.ceil(size * 0.4f);
      int s = (int) Math.ceil(size) + pad * 2;
      if (s <= 0) return null;
      try { b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); } catch (Throwable t) { return null; }
      Canvas cv = new Canvas(b);
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setColor(0xFF8B5CF6);
      p.setAlpha(Math.round(op * 255));
      p.setMaskFilter(new BlurMaskFilter(1.17f * d, BlurMaskFilter.Blur.NORMAL));
      Path hp = heart(size, s / 2f, s / 2f, 0f);
      cv.drawPath(hp, p);
      blooms.put(key, b);
      return b;
    }
  }

  // ---------- small helpers ----------
  public static View block(Context c, int color, float radiusDp) {
    View v = new View(c);
    v.setBackground(new CardBg(color, 0, radiusDp, 0f, 0f, 0f, 0f));
    return v;
  }

  public static int alpha(int color, float a) {
    return (color & 0x00FFFFFF) | (Math.round(a * 255) << 24);
  }

  // ---------- progress track ----------
  public static class Track extends View {
    private final float frac;
    public Track(Context c, float f) { super(c); frac = Math.max(0f, Math.min(1f, f)); }
    @Override protected void onDraw(Canvas cv) {
      float h = getHeight(), w = getWidth();
      float r = h / 2f;
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setColor(0xFFE9E0FB);
      cv.drawRoundRect(0, 0, w, h, r, r, p);
      float fw = w * frac;
      if (fw > 0f) {
        p.setShader(new LinearGradient(w - fw, 0, w, 0, 0xFF4B2FD6, 0xFFA98BFF, Shader.TileMode.CLAMP));
        cv.drawRoundRect(w - fw, 0, w, h, Math.min(r, fw / 2f), Math.min(r, fw / 2f), p);
      }
    }
  }

  // ---------- bottom bar surface: top-only border, top-rounded ----------
  public static class NavBg extends Drawable {
    @Override public void draw(Canvas cv) {
      android.graphics.Rect b = getBounds();
      float d = DENSITY;
      float r = 14.7f * d;
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setColor(0xE0FFFFFF);
      RectF rr = new RectF(b.left, b.top, b.right, b.bottom + r);
      cv.drawRoundRect(rr, r, r, p);
      Path path = new Path();
      path.moveTo(b.left, b.bottom);
      path.lineTo(b.left, b.top + r);
      path.quadTo(b.left, b.top, b.left + r, b.top);
      path.lineTo(b.right - r, b.top);
      path.quadTo(b.right, b.top, b.right, b.top + r);
      path.lineTo(b.right, b.bottom);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(1f);
      p.setColor(0xF2E9E1FA);
      cv.drawPath(path, p);
    }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
  }

  /** Soft box shadow drawn as its own view behind a card: shrink-free, falls off outside the card only. */
  public static class ShadowView extends View {
    private final float radiusDp, alpha, sigmaDp, dyDp, insetDp, marginDp;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path band = new Path();

    public ShadowView(Context c, float radiusDp, float alpha, float sigmaDp, float dyDp, float insetDp) {
      super(c);
      this.radiusDp = radiusDp;
      this.alpha = alpha;
      this.sigmaDp = sigmaDp;
      this.dyDp = dyDp;
      this.insetDp = insetDp;
      this.marginDp = sigmaDp * 2f + 4f;
    }

    public float margin() { return marginDp; }

    @Override protected void onDraw(Canvas cv) {
      float d = getResources().getDisplayMetrics().density;
      float m = marginDp * d;
      float w = getWidth() - 2 * m, h = getHeight() - 2 * m;
      if (w <= 0 || h <= 0) return;
      RectF card = new RectF(m, m, m + w, m + h);
      float radius = radiusDp * d;
      float spread = sigmaDp * d * 2f;
      float dy = dyDp * d;
      float inset = insetDp * d;
      int steps = 14;
      double sum = 0;
      double[] wt = new double[steps + 1];
      for (int i = 1; i <= steps; i++) {
        double u = 1.0 - (double) i / steps;
        wt[i] = u * u;
        sum += wt[i];
      }
      for (int i = steps; i >= 1; i--) {
        float k = spread * i / steps;
        float a = (float) (alpha * wt[i] / sum);
        paint.setColor(Color.argb(Math.max(1, Math.round(a * 255f)), 60, 32, 150));
        band.reset();
        band.setFillType(Path.FillType.EVEN_ODD);
        band.addRoundRect(card, radius, radius, Path.Direction.CW);
        RectF outer = new RectF(card.left - inset - k, card.top + dy - inset - k,
                                card.right + inset + k, card.bottom + dy + inset + k);
        band.addRoundRect(outer, radius + k, radius + k, Path.Direction.CW);
        cv.drawPath(band, paint);
      }
    }
  }

  /** rounded rect with a dashed border, for the upload tile. shape drawables cannot dash. */
  public static class DashBg extends android.graphics.drawable.Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final int fill, stroke;
    private final float radius;

    public DashBg(int fill, int stroke, float radiusDp) {
      this.fill = fill; this.stroke = stroke; this.radius = radiusDp;
    }

    @Override public void draw(Canvas cv) {
      r.set(getBounds());
      float d = r.width() > 0 ? 1f : 1f;
      path.reset();
      path.addRoundRect(r, radius * 3f, radius * 3f, Path.Direction.CW);
      p.setStyle(Paint.Style.FILL);
      p.setColor(fill);
      p.setPathEffect(null);
      cv.drawPath(path, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2f);
      p.setColor(stroke);
      p.setPathEffect(new android.graphics.DashPathEffect(new float[]{12f, 8f}, 0f));
      cv.drawPath(path, p);
      p.setPathEffect(null);
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
  }
}
