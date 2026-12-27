package com.toto.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.toto.core.Kit;
import com.toto.core.Novels;
import java.util.ArrayList;
import java.util.List;

/** القراءة: ورقة بضوء وحبيبات، صور بتتحرك مع الكلام، ونهاية بطلب رواية. */
public class Reader extends FrameLayout {
  private final Activity a;
  private final Novels.Novel n;
  private final ScrollView sc;
  private final Atmosphere atm;
  private final ProgressLine line;
  private final TextView pageLabel;
  private final Heart heart;
  private final List<View> parallax = new ArrayList<View>();
  private final List<Integer> baseTop = new ArrayList<Integer>();
  private boolean ended = false;
  private ValueAnimator beamAnim;
  private final boolean reduced;

  public Reader(Activity act, Novels.Novel novel) {
    super(act);
    a = act; n = novel;
    reduced = Ease.reduced(act);
    setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

    atm = new Atmosphere(act);
    addView(atm, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    sc = new ScrollView(act);
    sc.setFillViewport(true);
    sc.setClipToPadding(false);
    sc.setVerticalScrollBarEnabled(false);
    LinearLayout col = Kit.col(act);
    col.setPadding(d(20), d(112), d(20), d(40));
    sc.addView(col);
    addView(sc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    String chapter = null;
    for (int i = 0; i < n.pages.size(); i++) {
      Novels.Page p = n.pages.get(i);
      if (p.chapter != null && p.chapter.length() > 0 && !p.chapter.equals(chapter)) {
        chapter = p.chapter;
        TextView lab = Kit.text(act, chapter, 12, 0xFF7C5CFF, 700);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = d(16);
        col.addView(lab, lp);
      }
      if ("image".equals(p.kind)) {
        Cover img = new Cover(act);
        img.radiusDp = 16;
        img.n = n;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(150));
        lp.bottomMargin = d(9);
        col.addView(img, lp);
        parallax.add(img);
        if (p.caption != null && p.caption.length() > 0) {
          TextView cap = Kit.text(act, p.caption, 11, 0xFF9A94B8, 400);
          LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          cp.bottomMargin = d(16);
          col.addView(cap, cp);
        }
      } else {
        TextView t = Kit.text(act, p.body, 18.5f, 0xFF241D4A, 400);
        t.setTypeface(Novels.naskh(act));
        android.graphics.Paint.FontMetrics fm = t.getPaint().getFontMetrics();
        float lineH = fm.descent - fm.ascent;
        float target = 1.78f * Kit.dpf(act, 18.5f);
        t.setLineSpacing(Math.max(0f, target - lineH), 1f);
        t.setGravity(Gravity.RIGHT);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (android.os.Build.VERSION.SDK_INT >= 26) t.setJustificationMode(0);
        t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = d(16);
        col.addView(t, lp);
      }
    }

    // النهاية
    View rule = new View(act);
    rule.setBackgroundColor(0xFFECE6F8);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
    rp.topMargin = d(10);
    col.addView(rule, rp);
    col.addView(Kit.space(act, 22));
    heart = new Heart(act);
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(d(30), d(30));
    hp.gravity = Gravity.CENTER_HORIZONTAL;
    col.addView(heart, hp);
    col.addView(Kit.space(act, 12));
    col.addView(Kit.text(act, "خلصت الرواية", 22, Kit.INK, 700, Gravity.CENTER));
    col.addView(Kit.space(act, 8));
    col.addView(Kit.text(act, n.pages.size() + " صفحة · " + daysText(Novels.days(act, n.id)) + " معاها", 12, 0xFF9A94B8, 400, Gravity.CENTER));
    col.addView(Kit.space(act, 20));

    final Wish wish = new Wish(act);
    col.addView(wish, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(50)));
    wish.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        if (wish.done) return;
        wish.trigger();
        Novels.request(act, n.id);
      }
    });

    // الهيدر: خلفية صلبة، العدّاد جواه، وخط التقدم جزء منه
    LinearLayout headBox = Kit.col(act);
    headBox.setBackgroundColor(0xFFF8F4FF);
    int status = statusBar(act);
    LinearLayout head = Kit.row(act);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.setPadding(d(20), status + d(8), d(20), d(8));
    FrameLayout back = new FrameLayout(act);
    back.setBackground(Kit.bg(0xFFEFE8FF, 17, act));
    back.addView(new Chevron(act), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
    head.addView(back, new LinearLayout.LayoutParams(d(34), d(34)));
    TextView title = Kit.text(act, n.title, 13, 0xFF6E6890, 600);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = d(12);
    tp.rightMargin = d(8);
    head.addView(title, tp);
    pageLabel = Kit.text(act, "صفحة 1 من " + Math.max(1, n.pages.size()), 11, 0xFF9A94B8, 400);
    pageLabel.setGravity(Gravity.LEFT);
    head.addView(pageLabel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    headBox.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    line = new ProgressLine(act);
    headBox.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(2)));
    addView(headBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    headBox.post(new Runnable() {
      public void run() {
        ViewGroup col = (ViewGroup) sc.getChildAt(0);
        col.setPadding(d(20), Math.max(d(120), headBox.getHeight() + d(20)), d(20), d(40));
      }
    });

    sc.setOnScrollChangeListener(new View.OnScrollChangeListener() {
      public void onScrollChange(View v, int x, int y, int ox, int oy) { onScroll(y); }
    });
    post(new Runnable() { public void run() { onScroll(0); startBeam(); } });
  }

  private void close() {
    ViewGroup p = (ViewGroup) getParent();
    if (p != null) p.removeView(this);
  }

  private void onScroll(int y) {
    int max = Math.max(1, sc.getChildAt(0).getHeight() - sc.getHeight());
    float f = Math.min(1f, y / (float) max);
    atm.setScroll(y, max);
    line.set(f);
    int total = Math.max(1, n.pages.size());
    pageLabel.setText("صفحة " + Math.min(total, 1 + (int) (f * (total - 1))) + " من " + total);
    for (int i = 0; i < parallax.size(); i++) parallax.get(i).setTranslationY(-y * 0.11f);
    if (f > 0.985f && !ended) { ended = true; atm.setQuiet(true); heart.pop(); }
    Novels.setPage(a, n.id, 1 + (int) (f * (total - 1)));
  }

  private void startBeam() {
    if (reduced) return;
    beamAnim = ValueAnimator.ofFloat(0f, 1f);
    beamAnim.setDuration(3600);
    beamAnim.setRepeatCount(ValueAnimator.INFINITE);
    beamAnim.setInterpolator(new LinearInterpolator());
    beamAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      public void onAnimationUpdate(ValueAnimator v) { atm.setBeam((Float) v.getAnimatedValue()); }
    });
    beamAnim.start();
  }

  private int d(float v) { return Kit.dp(a, v); }

  private static String daysText(int d) {
    if (d <= 1) return "يوم واحد";
    if (d == 2) return "يومين";
    if (d <= 10) return d + " أيام";
    return d + " يوم";
  }

  private static int statusBar(Activity c) {
    try {
      int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
      return id > 0 ? c.getResources().getDimensionPixelSize(id) : Kit.dp(c, 24);
    } catch (Throwable t) { return Kit.dp(c, 24); }
  }

  /** سهم رجوع للشمال؟ لأ — في RTL بيرجع لليمين. */
  static class Chevron extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Chevron(Activity c) {
      super(c);
      p.setColor(0xFF5B3FE0);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(Kit.dpf(c, 2));
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setStrokeJoin(Paint.Join.ROUND);
    }
    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      float cx = w / 2f, cy = h / 2f, k = Kit.dpf(getContext(), 5);
      Path path = new Path();
      path.moveTo(cx - k * 0.6f, cy - k);
      path.lineTo(cx + k * 0.5f, cy);
      path.lineTo(cx - k * 0.6f, cy + k);
      cv.drawPath(path, p);
    }
  }

  /** خط التقدم 2dp. */
  static class ProgressLine extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float f = 0f;
    ProgressLine(Activity c) { super(c); }
    void set(float v) { f = v; invalidate(); }
    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      p.setColor(0xFFEDE7FF); cv.drawRect(0, 0, w, h, p);
      p.setColor(0xFF7C5CFF); cv.drawRect(w - w * f, 0, w, h, p);
    }
  }

  /** قلب متدرج. */
  static class Heart extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = Kit.path(com.toto.core.Mark.HEART, 1f);
    private float scale = 1f;
    Heart(Activity c) { super(c); }
    void pop() {
      if (Ease.reduced(getContext())) return;
      ValueAnimator v = ValueAnimator.ofFloat(0.86f, 1.12f, 1f);
      v.setDuration(640); v.setInterpolator(Ease.EMPH_DECEL);
      v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(ValueAnimator x) { scale = (Float) x.getAnimatedValue(); invalidate(); }
      });
      v.start();
    }
    protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      if (w <= 0) return;
      p.setShader(new LinearGradient(0, 0, w, h, new int[]{0xFF8B67FF, 0xFF7C5CFF, 0xFF5B3FE0}, null, Shader.TileMode.CLAMP));
      float k = scale * (Math.min(w, h) / 24f);
      cv.save();
      cv.translate(w / 2f, h / 2f);
      cv.scale(k, k);
      cv.translate(-12f, -12f);
      cv.drawPath(path, p);
      cv.restore();
    }
  }

  /** زر الأمنية: القلب بيكبر ويذوب جوه الزر وحلقة نور بتتوسع. */
  static class Wish extends FrameLayout {
    private final TextView label;
    private final Heart heart;
    private final Ring ring;
    boolean done = false;
    Wish(final Activity c) {
      super(c);
      setBackground(Kit.grad(18, c));
      label = Kit.text(c, "ابعث لي روايات جديدة", 15, 0xFFFFFFFF, 600, Gravity.CENTER);
      addView(label, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      heart = new Heart(c);
      heart.setAlpha(0f);
      FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(Kit.dp(c, 26), Kit.dp(c, 26));
      hp.gravity = Gravity.CENTER;
      addView(heart, hp);
      ring = new Ring(c);
      ring.setAlpha(0f);
      addView(ring, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }
    void trigger() {
      done = true;
      try { performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY); } catch (Throwable t) { }
      if (Ease.reduced(getContext())) { label.setText("وصلت — هجهزلك واحدة"); return; }
      animate().scaleX(0.96f).scaleY(0.96f).setDuration(110).setInterpolator(Ease.EMPH_ACCEL)
          .withEndAction(new Runnable() {
            public void run() { animate().scaleX(1f).scaleY(1f).setDuration(170).setInterpolator(Ease.EMPH_DECEL).start(); }
          }).start();
      label.animate().alpha(0f).setDuration(120).start();
      heart.animate().alpha(1f).setDuration(120).start();
      ValueAnimator g = ValueAnimator.ofFloat(0.7f, 2.0f);
      g.setDuration(700); g.setStartDelay(240); g.setInterpolator(Ease.EMPH_DECEL);
      g.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(ValueAnimator v) {
          float s = (Float) v.getAnimatedValue();
          heart.setScaleX(s); heart.setScaleY(s);
          heart.setAlpha(Math.max(0f, 1f - (s - 0.7f) / 1.3f));
        }
      });
      g.addListener(new AnimatorListenerAdapter() {
        public void onAnimationEnd(Animator x) {
          heart.setAlpha(0f);
          label.setText("وصلت — هجهزلك واحدة");
          label.animate().alpha(1f).setDuration(200).start();
        }
      });
      g.start();
      ring.burst();
    }
  }

  /** حلقة نور بتتوسع من الزر وتذوب. */
  static class Ring extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float r = 0f, alpha = 0f;
    Ring(Activity c) { super(c); p.setStyle(Paint.Style.STROKE); }
    void burst() {
      ValueAnimator v = ValueAnimator.ofFloat(0f, 1f);
      v.setDuration(1000); v.setStartDelay(550); v.setInterpolator(Ease.EMPH_DECEL);
      v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
        public void onAnimationUpdate(ValueAnimator x) {
          float t = (Float) x.getAnimatedValue();
          r = 60f + 180f * t;
          alpha = 0.55f * (1f - t);
          setAlpha(1f);
          invalidate();
        }
      });
      v.start();
    }
    protected void onDraw(Canvas cv) {
      if (alpha <= 0f) return;
      int w = getWidth(), h = getHeight();
      p.setStrokeWidth(Kit.dpf(getContext(), 2));
      p.setColor(0xFFFFFFFF);
      p.setAlpha((int) (alpha * 255));
      cv.drawCircle(w / 2f, h / 2f, Kit.dpf(getContext(), r) / 2f, p);
    }
  }
}
