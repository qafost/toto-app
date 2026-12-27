package com.toto.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import com.toto.core.Kit;
import com.toto.core.Novels;

/** الغلاف بيقوم ويتمدد لحد الشاشة، والصورة جواه بتتحرك أبطأ. */
public class BookOpen extends View {
  private final Novels.Novel n;
  private final Cover art;
  private final RectF from = new RectF(), to = new RectF(), now = new RectF();
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path clip = new Path();
  private float t = 0f;
  private Runnable done;
  public void setOnBookOpened(Runnable r) { done = r; }

  public BookOpen(Activity c, Novels.Novel novel, RectF start, Runnable onDone) {
    super(c);
    n = novel;
    from.set(start);
    done = onDone;
    art = new Cover(c);
    art.n = novel;
    art.radiusDp = 0;
    art.bind(novel);
  }

  public void play() {
    if (Ease.reduced(getContext())) { if (done != null) done.run(); return; }
    ValueAnimator v = ValueAnimator.ofFloat(0f, 1f);
    v.setDuration(900);
    v.setInterpolator(Ease.EMPH);
    v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      public void onAnimationUpdate(ValueAnimator a) { t = (Float) a.getAnimatedValue(); invalidate(); }
    });
    v.addListener(new AnimatorListenerAdapter() {
      public void onAnimationEnd(Animator a) { if (done != null) done.run(); }
    });
    v.start();
  }

  protected void onDraw(Canvas cv) {
    int w = getWidth(), h = getHeight();
    if (w <= 0) return;
    to.set(0, 0, w, h);
    now.set(from.left + (to.left - from.left) * t, from.top + (to.top - from.top) * t,
        from.right + (to.right - from.right) * t, from.bottom + (to.bottom - from.bottom) * t);
    float rad = Kit.dpf(getContext(), 18 * (1f - t));
    clip.reset();
    clip.addRoundRect(now, rad, rad, Path.Direction.CW);
    cv.save();
    cv.clipPath(clip);
    art.measure(android.view.View.MeasureSpec.makeMeasureSpec((int) now.width(), android.view.View.MeasureSpec.EXACTLY),
        android.view.View.MeasureSpec.makeMeasureSpec((int) now.height(), android.view.View.MeasureSpec.EXACTLY));
    art.layout(0, 0, (int) now.width(), (int) now.height());
    cv.translate(now.left, now.top);
    art.draw(cv);
    cv.restore();

    // شعاع نور بيعدي على سطح الغلاف
    if (t > 0.1f && t < 0.7f) {
      float k = (t - 0.1f) / 0.6f;
      float x = now.left - now.width() * 0.4f + k * now.width() * 1.9f;
      p.setShader(new LinearGradient(x, now.top, x + now.width() * 0.5f, now.bottom,
          new int[]{0x00FFFFFF, 0x3DFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
      cv.save();
      cv.clipPath(clip);
      cv.drawRect(now, p);
      cv.restore();
      p.setShader(null);
    }
  }
}
