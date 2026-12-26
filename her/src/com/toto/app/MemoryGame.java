package com.toto.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.toto.core.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MemoryGame extends Activity {
  private LinearLayout grid;
  private int[] state;
  private int first = -1, second = -1, matched = 0, moves = 0;
  private int pairs = 6;
  private List<Store.Mem> mems;
  private boolean busy = false;
  private TextView movesLabel;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    Core.init(getApplicationContext(), true);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    LinearLayout root = U.col(this);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setBackground(U.pageBg(this));
    root.setPadding(U.dp(this, 18), U.dp(this, 16), U.dp(this, 18), U.dp(this, 16));

    LinearLayout head = U.row(this);
    LinearLayout back = U.col(this);
    back.setGravity(Gravity.CENTER);
    back.setBackground(U.bg(U.CARD, 100, this));
    back.addView(U.icon(this, R.drawable.ic_back, U.INK, 18));
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { finish(); }
    });
    head.addView(back, U.lpm(this, 40, 40));
    TextView title = U.text(this, "ذاكرة بصورنا", 18f, U.INK, 700);
    title.setGravity(Gravity.RIGHT);
    LinearLayout.LayoutParams tlp = U.lpw(1);
    tlp.rightMargin = U.dp(this, 12);
    head.addView(title, tlp);
    root.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    movesLabel = U.text(this, "", 12f, U.MUTED, 500);
    movesLabel.setGravity(Gravity.RIGHT);
    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    mlp.topMargin = U.dp(this, 6);
    root.addView(movesLabel, mlp);

    grid = U.col(this);
    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
    glp.topMargin = U.dp(this, 12);
    root.addView(grid, glp);
    setContentView(root);

    mems = Store.get(this).mems();
    pairs = Math.min(6, Math.max(3, mems.size()));
    if (mems.size() >= 3) pairs = Math.min(6, mems.size());
    else pairs = 3;
    build();
  }

  private void build() {
    List<Integer> cards = new ArrayList<Integer>();
    for (int i = 0; i < pairs; i++) { cards.add(i); cards.add(i); }
    Collections.shuffle(cards);
    state = new int[cards.size()];
    for (int i = 0; i < cards.size(); i++) state[i] = cards.get(i);
    grid.removeAllViews();
    int perRow = 3;
    LinearLayout row = null;
    for (int i = 0; i < state.length; i++) {
      if (i % perRow == 0) {
        row = U.row(this);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        grid.addView(row, rlp);
      }
      final int idx = i;
      LinearLayout cell = U.card(this, U.SOFT, 18);
      cell.setBackground(U.surface(U.SURFACE, 18, this));
      cell.setGravity(Gravity.CENTER);
      cell.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { flip(idx, (LinearLayout) v); }
      });
      LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
      clp.leftMargin = U.dp(this, 5);
      clp.rightMargin = U.dp(this, 5);
      clp.topMargin = U.dp(this, 5);
      clp.bottomMargin = U.dp(this, 5);
      row.addView(cell, clp);
    }
    updateLabel();
  }

  private void updateLabel() {
    movesLabel.setText("حركات: " + moves + " · " + matched + " من " + pairs + " زوج");
  }

  private void flip(int idx, LinearLayout cell) {
    if (busy) return;
    if (cell.getTag() != null) return;
    cell.setTag("open");
    cell.setBackground(U.bg(U.CARD, 18, this));
    cell.removeAllViews();
    if (mems.size() >= pairs && idx < state.length && state[idx] < mems.size()) {
      ImageView iv = new ImageView(this);
      iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
      Img.load(iv, mems.get(state[idx]).path, 480);
      cell.addView(iv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    } else {
      TextView t = U.text(this, String.valueOf(state[idx] + 1), 26f, U.PRIMARY, 700);
      t.setGravity(Gravity.CENTER);
      cell.addView(t);
    }
    if (first == -1) { first = idx; return; }
    second = idx;
    moves++;
    updateLabel();
    busy = true;
    final int f = first, s = second;
    grid.postDelayed(new Runnable() {
      public void run() {
        if (state[f] == state[s]) {
          matched++;
          updateLabel();
          hide(f); hide(s);
          if (matched == pairs) {
            TextView done = U.text(MemoryGame.this, "خلصتوها ♥ " + moves + " حركة", 16f, U.PRIMARY, 700);
            done.setGravity(Gravity.CENTER);
            grid.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
          }
        } else {
          hide(f); hide(s);
        }
        first = -1; second = -1; busy = false;
      }
    }, 700);
  }

  private void hide(int idx) {
    try {
      LinearLayout row = (LinearLayout) grid.getChildAt(idx / 3);
      LinearLayout cell = (LinearLayout) row.getChildAt(idx % 3);
      boolean wasMatch = state[idx] >= 0;
      cell.setTag(null);
      cell.removeAllViews();
      cell.setBackground(U.bg(U.SOFT, 18, this));
    } catch (Throwable t) { }
  }
}
