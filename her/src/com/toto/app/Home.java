package com.toto.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.toto.core.*;

/** صفحة واحدة: ألبوم الروايات. الباقي اتشال. */
public class Home extends Activity {
  private FrameLayout root;

  private int dp(float v) { return Kit.dp(this, v); }

  protected void onCreate(Bundle b) {
    setTheme(R.style.AppTheme);
    super.onCreate(b);
    Core.init(getApplicationContext(), true);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    try {
      Notif.channels(this);
      root = new FrameLayout(this);
      root.setBackground(Kit.bgGrad(this));
      root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      setContentView(root);
      if (!Secret.ready()) showPair(); else showNovels();
      if (b == null) SplashPortal.attach(this);
    } catch (Throwable t) {
      setContentView(U.crashView(this, t));
    }
  }

  private void showPair() {
    root.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setBackground(Kit.bgGrad(this));
    col.setPadding(dp(28), dp(90), dp(28), dp(40));
    col.setGravity(Gravity.TOP);
    View mark = Kit.markTile(this, 64);
    col.addView(mark);
    col.addView(Kit.space(this, 26));
    col.addView(Kit.text(this, "كود التوتو", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 10));
    col.addView(Kit.text(this, "اكتبي الكود اللي جالك من محمد، مرة واحدة بس.", 15, Kit.INK60, 400));
    col.addView(Kit.space(this, 26));
    final EditText in = new EditText(this);
    in.setHint("••••••••");
    in.setTextSize(18);
    in.setTextColor(Kit.INK);
    in.setHintTextColor(Kit.INK40);
    in.setTypeface(Kit.font(this, 600));
    in.setGravity(Gravity.CENTER);
    in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
    in.setBackground(Kit.bg(Kit.TINT, 24, this));
    in.setPadding(dp(18), dp(14), dp(18), dp(14));
    in.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(in, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
    col.addView(Kit.space(this, 16));
    final TextView err = Kit.text(this, "", 13, 0xFFD2486B, 500, Gravity.CENTER);
    col.addView(err);
    col.addView(Kit.space(this, 8));
    TextView go = Kit.primaryButton(this, "يلا", new View.OnClickListener() {
      public void onClick(View v) {
        String c = Secret.normalize(in.getText().toString());
        if (c.length() < 6) { err.setText("الكود ناقص، جرّبي تاني"); return; }
        Secret.save(c);
        showNovels();
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    root.addView(col);
  }

  private void showNovels() {
    root.removeAllViews();
    java.util.List<Novels.Novel> list = Novels.all(this, true);
    ScrollView sc = new ScrollView(this);
    sc.setFillViewport(true);
    sc.setClipToPadding(false);
    LinearLayout col = Kit.col(this);
    col.setBackground(Kit.bgGrad(this));
    col.setPadding(dp(24), dp(52), dp(24), dp(32));
    sc.addView(col);

    LinearLayout head = Kit.row(this);
    head.setGravity(Gravity.CENTER_VERTICAL);
    View mark = Kit.markTile(this, 34);
    head.addView(mark);
    View gap = new View(this);
    head.addView(gap, new LinearLayout.LayoutParams(dp(12), 1));
    LinearLayout ht = Kit.col(this);
    ht.addView(Kit.text(this, "رواياتك", 34, Kit.INK, 700));
    ht.addView(Kit.space(this, 8));
    String sub;
    if (list.isEmpty()) sub = "";
    else if (list.size() == 1) sub = "رواية واحدة بتستنيك";
    else sub = list.size() + " روايات · واحدة بتستنيك";
    ht.addView(Kit.text(this, sub, 13, 0xFF9A94B8, 400));
    head.addView(ht, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    col.addView(head);
    col.addView(Kit.space(this, 26));

    if (list.isEmpty()) {
      TextView empty = Kit.text(this, "لسه مفيش روايات — أول واحدة توصلك هتلاقيها هنا", 15, 0xFF9A94B8, 400, Gravity.CENTER);
      empty.setPadding(0, dp(80), 0, dp(80));
      col.addView(empty);
    } else {
      for (int i = 0; i < list.size(); i += 2) {
        LinearLayout row = Kit.row(this);
        row.setGravity(Gravity.TOP);
        for (int j = i; j < Math.min(i + 2, list.size()); j++) {
          final Novels.Novel n = list.get(j);
          LinearLayout cell = Kit.col(this);
          FrameLayout fr = new FrameLayout(this);
          Cover cv = new Cover(this);
          cv.bind(n);
          int total = n.pages.size();
          int at = Novels.page(this, n.id);
          if (at > 0 && at < total) { cv.showProgress = true; cv.progress = at / (float) total; }
          fr.addView(cv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(218)));
          cell.addView(fr, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(218)));
          TextView title = Kit.text(this, n.title, 15, Kit.INK, 600);
          title.setMinHeight(dp(40));
          title.setGravity(Gravity.BOTTOM | Gravity.RIGHT);
          LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          tp.topMargin = dp(12);
          cell.addView(title, tp);
          String meta = (at > 0 && at < total) ? ("صفحة " + (at + 1) + " من " + total) : n.author;
          TextView mt = Kit.text(this, meta, 11, (at > 0 && at < total) ? 0xFF7C5CFF : 0xFF9A94B8, (at > 0 && at < total) ? 600 : 400);
          LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          mp.topMargin = dp(8);
          cell.addView(mt, mp);
          cell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNovel(n, v); }
          });
          LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
          cp.setMargins(j == i ? 0 : dp(9), 0, j == i ? dp(9) : 0, dp(24));
          row.addView(cell, cp);
        }
        col.addView(row);
      }
    }
    root.addView(sc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    Novels.sync(this, new Runnable() {
      public void run() { runOnUiThread(new Runnable() { public void run() { } }); }
    });
  }

  private void openNovel(final Novels.Novel n, View cell) {
    final Reader r = new Reader(this, n);
    r.setBackground(Kit.bgGrad(this));
    r.setAlpha(0f);
    root.addView(r, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    final android.graphics.RectF from = new android.graphics.RectF();
    if (cell != null) {
      int[] loc = new int[2];
      cell.getLocationInWindow(loc);
      int[] rl = new int[2];
      root.getLocationInWindow(rl);
      from.set(loc[0] - rl[0], loc[1] - rl[1], loc[0] - rl[0] + cell.getWidth(), loc[1] - rl[1] + cell.getHeight());
    } else {
      from.set(root.getWidth() / 2f - dp(81), root.getHeight() / 2f - dp(109), root.getWidth() / 2f + dp(81), root.getHeight() / 2f + dp(109));
    }
    final BookOpen open = new BookOpen(this, n, from, null);
    open.setTag("bookopen");
    open.setOnBookOpened(new Runnable() {
      public void run() {
        r.animate().alpha(1f).setDuration(320).setInterpolator(Ease.STD_DECEL).start();
        View o = root.findViewWithTag("bookopen");
        if (o != null) root.removeView(o);
        showChapterCard(n, r);
      }
    });
    root.addView(open, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    open.play();
  }

  private void showChapterCard(Novels.Novel n, final Reader r) {
    String ch = null;
    for (Novels.Page p : n.pages) if (p.chapter != null && p.chapter.length() > 0) { ch = p.chapter; break; }
    if (ch == null) return;
    String key = "ch-" + n.id + "-" + ch;
    android.content.SharedPreferences sp = getSharedPreferences("read", 0);
    if (sp.getBoolean(key, false)) return;
    sp.edit().putBoolean(key, true).apply();
    final FrameLayout[] holder = new FrameLayout[1];
    ChapterCard card = new ChapterCard(this, n, ch, Novels.page(this, n.id) + 1, Math.max(1, n.pages.size()), new Runnable() {
      public void run() { if (holder[0] != null) root.removeView(holder[0]); }
    });
    holder[0] = card;
    root.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }
}
