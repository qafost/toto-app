package com.toto.app;

import android.animation.TimeInterpolator;
import android.provider.Settings;
import android.content.Context;

/** منحنيات السبيك + احترام reduced motion. */
public final class Ease implements TimeInterpolator {
  public static final Ease EMPH = new Ease(0.2f, 0f, 0f, 1f);
  public static final Ease EMPH_DECEL = new Ease(0.05f, 0.7f, 0.1f, 1f);
  public static final Ease STD_DECEL = new Ease(0f, 0f, 0f, 1f);
  public static final Ease EMPH_ACCEL = new Ease(0.3f, 0f, 0.8f, 0.15f);
  public static final Ease LINEAR = new Ease(0f, 0f, 1f, 1f);

  private final float x1, y1, x2, y2;

  public Ease(float a, float b, float c, float d) { x1 = a; y1 = b; x2 = c; y2 = d; }

  private float bez(float p1, float p2, float t) {
    float u = 1f - t;
    return 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t;
  }

  public float getInterpolation(float in) {
    if (in <= 0f) return 0f;
    if (in >= 1f) return 1f;
    float lo = 0f, hi = 1f, t = in;
    for (int i = 0; i < 12; i++) {
      t = (lo + hi) / 2f;
      float x = bez(x1, x2, t);
      if (x < in) lo = t; else hi = t;
    }
    return bez(y1, y2, t);
  }

  /** لو الأنيميشن مقفول في النظام، بنشيل الحركة ونسيب الحالة النهائية. */
  public static boolean reduced(Context c) {
    try {
      return Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
    } catch (Throwable t) { return false; }
  }

  private Ease() { this(0f, 0f, 1f, 1f); }
}
