package com.toto.app;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.toto.core.Kit;
import com.toto.core.Novels;

/** كارت الفصل: لحظة واحدة أول ما الفصل يبدأ، وبعدها ما بيرجعش. */
public class ChapterCard extends FrameLayout {
  public ChapterCard(final Activity c, Novels.Novel n, String chapter, int page, int total, Runnable after) {
    super(c);
    setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    final boolean reduced = Ease.reduced(c);

    Cover bg = new Cover(c);
    bg.n = n;
    bg.radiusDp = 0;
    bg.showText = true;
    bg.bind(n);
    addView(bg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    View scrim = new View(c);
    scrim.setBackgroundColor(0x660F0A22);
    addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    LinearLayout col = Kit.col(c);
    col.setGravity(Gravity.CENTER);
    col.setPadding(Kit.dp(c, 26), 0, Kit.dp(c, 26), 0);
    addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    final TextView kicker = Kit.text(c, chapter, 14, 0xCCFFFFFF, 600, Gravity.CENTER);
    col.addView(kicker);
    col.addView(Kit.space(c, 14));
    final TextView title = Kit.text(c, n.title, 38, 0xFFFFFFFF, 700, Gravity.CENTER);
    title.setTypeface(Novels.naskh(c));
    col.addView(title);
    col.addView(Kit.space(c, 18));
    final Rule rule = new Rule(c);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(Kit.dp(c, 72), Kit.dp(c, 2));
    rp.gravity = Gravity.CENTER_HORIZONTAL;
    col.addView(rule, rp);
    col.addView(Kit.space(c, 18));
    final TextView meta = Kit.text(c, "صفحة " + page + " من " + total + " · 8 دقايق قراية", 12, 0xCCFFFFFF, 400, Gravity.CENTER);
    col.addView(meta);

    if (reduced) {
      bg.setScaleX(1f);
      postDelayed(new Runnable() {
        public void run() { animate().alpha(0f).setDuration(150).withEndAction(after).start(); }
      }, 1200);
      return;
    }

    kicker.setAlpha(0f); title.setAlpha(0f); meta.setAlpha(0f); rule.setProgress(0f);
    bg.setScaleX(1.16f); bg.setScaleY(1.16f);
    bg.animate().scaleX(1f).scaleY(1f).setDuration(1040).setInterpolator(Ease.LINEAR).start();

    fade(kicker, 0, 480);
    title.setScaleX(1.14f); title.setScaleY(1.14f);
    title.setLetterSpacing(2.4f / 38f);
    title.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(180).setDuration(600).setInterpolator(Ease.EMPH_DECEL).start();
    android.animation.ValueAnimator ls = android.animation.ValueAnimator.ofFloat(2.4f / 38f, 0f);
    ls.setStartDelay(180); ls.setDuration(600); ls.setInterpolator(Ease.EMPH_DECEL);
    ls.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
      public void onAnimationUpdate(android.animation.ValueAnimator a) { title.setLetterSpacing((Float) a.getAnimatedValue()); }
    });
    ls.start();
    rule.run(360);
    fade(meta, 460, 500);

    postDelayed(new Runnable() {
      public void run() {
        animate().translationY(-Kit.dpf(c, 60)).alpha(0f).setDuration(420).setInterpolator(Ease.EMPH_ACCEL)
            .withEndAction(after).start();
      }
    }, 840);
  }

  private void fade(View v, int delay, int dur) {
    v.animate().alpha(1f).setStartDelay(delay).setDuration(dur).setInterpolator(Ease.STD_DECEL).start();
  }

  /** خط رفيع بيرسم من اليمين. */
  static class Rule extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float f = 0f;
    private final RectF r = new RectF();
    Rule(Activity c) { super(c); p.setColor(0xCCFFFFFF); }
    void setProgress(float v) { f = v; invalidate(); }
    void run(int delay) {
      android.animation.ValueAnimator v = android.animation.ValueAnimator.ofFloat(0f, 1f);
      v.setStartDelay(delay); v.setDuration(540); v.setInterpolator(Ease.EMPH_DECEL);
      v.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(android.animation.ValueAnimator a) { setProgress((Float) a.getAnimatedValue()); }
      });
      v.start();
    }
    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      r.set(w - w * f, 0, w, h);
      cv.drawRect(r, p);
    }
  }
}
