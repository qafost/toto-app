package com.toto.app;

import android.app.Activity;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.toto.core.*;
import org.json.JSONObject;
import java.util.Calendar;

public class BoxView extends Activity {
  private LinearLayout content;
  private Store.Box box;
  private MediaPlayer player;
  private boolean playing = false;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { boot(); } catch (Throwable t) { setContentView(U.crashView(this, t)); }
  }

  private void boot() {
    Core.init(getApplicationContext(), true);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    FrameLayout frame = new FrameLayout(this);
    frame.setBackground(U.pageBg(this));
    frame.addView(new U.Hearts(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    LinearLayout root = U.col(this);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.addView(header(), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    content = U.col(this);
    content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    content.setPadding(dp(18), dp(6), dp(18), dp(24));
    ScrollView sv = new ScrollView(this);
    sv.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    frame.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    setContentView(frame);
    box = Store.get(this).boxFor(J.today());
    if (box == null) {
      String last = Core.get("lastBoxId", "");
      if (last.length() > 0) box = Store.get(this).boxById(last);
    }
    fill();
    markOpened();
  }

  private void markOpened() {
    if (box == null) return;
    if (box.openedAt == 0) {
      long now = J.now();
      Store.get(this).markOpened(box.id, now);
      box.openedAt = now;
      try {
        JSONObject p = new JSONObject();
        p.put("box", box.id);
        p.put("when", now);
        Net.publish("ack", p);
      } catch (Throwable t) { }
      Core.set("lastBoxId", box.id);
    }
  }

  private int dp(float v) { return U.dp(this, v); }

  private View header() {
    LinearLayout h = U.row(this);
    h.setPadding(dp(18), dp(14), dp(18), dp(10));
    LinearLayout back = U.col(this);
    back.setGravity(Gravity.CENTER);
    back.setBackground(U.bg(U.CARD, 100, this));
    back.addView(U.icon(this, R.drawable.ic_back, U.INK, 18));
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { finish(); }
    });
    h.addView(back, U.lpm(this, 40, 40));
    LinearLayout mid = U.col(this);
    TextView title = U.heading(this, "صندوق النهاردة", 15f, U.INK);
    title.setGravity(Gravity.CENTER);
    mid.addView(title, mp());
    String sub = box == null ? J.arabicDate(J.today()) : J.arabicDate(box.date) + " · " + J.time12(box.openAt);
    TextView st = U.text(this, sub, 11f, U.MUTED, 500);
    st.setGravity(Gravity.CENTER);
    mid.addView(st, mp());
    h.addView(mid, U.lpw(1));
    View pad = new View(this);
    h.addView(pad, U.lpm(this, 40, 40));
    return h;
  }

  private LinearLayout.LayoutParams mp() {
    return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  private LinearLayout.LayoutParams mpGap(int g) {
    LinearLayout.LayoutParams p = mp();
    p.topMargin = dp(g);
    return p;
  }

  private void fill() {
    content.removeAllViews();
    if (box == null) {
      LinearLayout e = U.card(this, U.CARD, 24);
      e.setPadding(dp(20), dp(26), dp(20), dp(26));
      e.setGravity(Gravity.CENTER);
      e.addView(U.icon(this, R.drawable.ic_lock, 0xFFC4B5FD, 30));
      TextView t1 = U.text(this, "لسه مفيش صندوق", 15f, U.INK, 700);
      t1.setGravity(Gravity.CENTER);
      e.addView(t1, mpGap(10));
      TextView t2 = U.text(this, "أول ما محمد يحضّر صندوق، هتلاقيه هنا", 12.5f, U.MUTED, 500);
      t2.setGravity(Gravity.CENTER);
      e.addView(t2, mpGap(4));
      content.addView(e, mp());
      return;
    }

    LinearLayout mc = U.card(this, U.CARD, 24);
    mc.setPadding(dp(20), dp(18), dp(20), dp(16));
    TextView from = U.text(this, "رسالة من محمد", 12f, U.PRIMARY, 600);
    from.setGravity(Gravity.RIGHT);
    mc.addView(from, mp());
    if (box.body != null && box.body.length() > 0) {
      TextView body = U.text(this, box.body, 17.5f, U.INK, 500);
      body.setGravity(Gravity.RIGHT);
      body.setLineSpacing(dp(7), 1f);
      mc.addView(body, mpGap(10));
    }
    View div = new View(this);
    div.setBackgroundColor(U.LINE);
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
    dlp.topMargin = dp(14);
    mc.addView(div, dlp);
    LinearLayout meta = U.row(this);
    meta.setPadding(0, dp(12), 0, 0);
    LinearLayout av = U.col(this);
    av.setGravity(Gravity.CENTER);
    av.setBackground(U.bg(U.PRIMARY, 100, this));
    TextView avt = U.text(this, "م", 14f, Color.WHITE, 700);
    avt.setGravity(Gravity.CENTER);
    av.addView(avt);
    meta.addView(av, U.lpm(this, 34, 34));
    TextView who = U.text(this, "محمد · " + J.clock(box.ts), 12f, U.MUTED, 500);
    who.setGravity(Gravity.RIGHT);
    LinearLayout.LayoutParams wlp = U.lpw(1);
    wlp.rightMargin = dp(10);
    meta.addView(who, wlp);
    mc.addView(meta, mp());
    content.addView(mc, mp());

    if (box.mediaPath != null && box.mediaPath.length() > 0 && box.mediaPath.endsWith(".m4a")) {
      content.addView(voiceCard(), mpGap(12));
    } else if (box.mediaPath != null && box.mediaPath.length() > 0) {
      LinearLayout pc = U.card(this, U.CARD, 20);
      pc.setPadding(dp(8), dp(8), dp(8), dp(8));
      ImageView iv = new ImageView(this);
      iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
      iv.setBackgroundColor(U.SOFT);
      Img.load(iv, box.mediaPath, 1080);
      pc.addView(iv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(240)));
      content.addView(pc, mpGap(12));
    }

    LinearLayout rc = U.card(this, U.CARD, 24);
    rc.setPadding(dp(20), dp(18), dp(20), dp(18));
    TextView rt = U.text(this, "ردّي عليه", 14f, U.INK, 700);
    rt.setGravity(Gravity.RIGHT);
    rc.addView(rt, mp());
    TextView rs = U.text(this, "قلبك بيوصله على طول", 12f, U.MUTED, 500);
    rs.setGravity(Gravity.RIGHT);
    rc.addView(rs, mpGap(3));
    final TextView btn = U.softButton(this, Core.get("replied_" + box.id, "0").equals("1") ? "وصل ♥" : "ابعتيله قلب ♥", null);
    btn.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        try {
          JSONObject p = new JSONObject();
          p.put("n", 1);
          Net.publish("heart", p);
        } catch (Throwable t) { }
        Core.addHeart(1);
        Core.set("replied_" + box.id, "1");
        btn.setText("وصل ♥");
        Toast.makeText(BoxView.this, "قلبك وصل ♥", Toast.LENGTH_SHORT).show();
      }
    });
    rc.addView(btn, mpGap(12));
    content.addView(rc, mpGap(12));

    TextView next = U.text(this, "الصندوق الجاي " + tomorrowLabel() + " " + J.time12(Core.open()), 12f, U.MUTED, 500);
    next.setGravity(Gravity.CENTER);
    content.addView(next, mpGap(18));
  }

  private String tomorrowLabel() {
    Calendar c = Calendar.getInstance();
    c.add(Calendar.DAY_OF_MONTH, 1);
    return "بكرة";
  }

  private View voiceCard() {
    LinearLayout vc = U.card(this, U.CARD, 20);
    vc.setPadding(dp(14), dp(12), dp(14), dp(12));
    LinearLayout r = U.row(this);
    final TextView play = U.button(this, "▶", U.PRIMARY, Color.WHITE, null);
    play.setWidth(dp(48));
    play.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { toggleVoice(); }
    });
    r.addView(play, U.lpm(this, 48, 48));
    LinearLayout bars = U.row(this);
    for (int i = 0; i < 26; i++) {
      View b = new View(this);
      int h = 8 + (int) (Math.abs(Math.sin(i * 1.7)) * 22);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(3), dp(h));
      p.leftMargin = dp(2);
      b.setBackground(U.bg(i % 3 == 0 ? U.MID : U.LIGHT, 100, this));
      bars.addView(b, p);
    }
    bars.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams blp = U.lpw(1);
    blp.rightMargin = dp(12);
    r.addView(bars, blp);
    vc.addView(r, mp());
    TextView cap = U.text(this, "رسالة صوتية من محمد", 11f, U.MUTED, 500);
    cap.setGravity(Gravity.RIGHT);
    vc.addView(cap, mpGap(8));
    return vc;
  }

  private void toggleVoice() {
    try {
      if (player == null) {
        player = new MediaPlayer();
        player.setDataSource(box.mediaPath);
        player.prepare();
        player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
          public void onCompletion(MediaPlayer mp) { playing = false; }
        });
      }
      if (playing) {
        player.pause();
        playing = false;
      } else {
        player.start();
        playing = true;
      }
    } catch (Throwable t) {
      Toast.makeText(this, "مش قادرة أشغل الصوت", Toast.LENGTH_SHORT).show();
    }
  }

  protected void onDestroy() {
    try { if (player != null) { player.release(); player = null; } } catch (Throwable t) { }
    super.onDestroy();
  }
}
