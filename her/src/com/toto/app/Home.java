package com.toto.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.toto.core.*;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.List;

public class Home extends Activity {
  private LinearLayout content;
  private Px.Abs nav;
  private Px.Hearts heartsV;
  private int tab = 0;
  private String[] navTitles = {"الرئيسية", "ذكريات", "ألعاب", "المزيد"};
  private int[] navIcons = {R.drawable.ic_home, R.drawable.ic_photos, R.drawable.ic_games, R.drawable.ic_more};
  private TextView[] navLabels = new TextView[4];
  private ImageView[] navIconsV = new ImageView[4];
  private static String draft = "";

  private final Runnable refresh = new Runnable() {
    public void run() { show(tab); }
  };

  private boolean failed = false;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { boot(); } catch (Throwable t) { failed = true; setContentView(U.crashView(this, t)); }
  }

  private void boot() {
    Core.init(getApplicationContext(), true);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    Notif.channels(this);
    Sync.setIcon(R.drawable.ic_heart);
    FrameLayout frame = new FrameLayout(this);
    frame.addView(new Px.Wash(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    heartsV = new Px.Hearts(this, 1f);
    frame.addView(heartsV, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    LinearLayout root = U.col(this);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    content = U.col(this);
    content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    nav = new Px.Abs(this, 68f);
    nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));
    buildNav();
    frame.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    setContentView(frame);
    show(0);
    Sync.start(this);
    Alarms.schedule(this);
    askPermission();
    try { Net.publish("hello", new JSONObject()); } catch (Throwable t) { }
  }

  protected void onResume() {
    super.onResume();
    if (failed) return;
    Core.onChange(refresh);
    show(tab);
  }

  protected void onPause() {
    super.onPause();
    Core.offChange(refresh);
  }

  private void askPermission() {
    try {
      if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 12);
      }
    } catch (Throwable t) { }
  }

  private void buildNav() {
    nav.removeAllViews();
    View bar = new View(this);
    bar.setBackground(new Px.NavBg());
    nav.put(bar, 10f, 0f, 340f, 48.7f);
    int[] icons = {R.drawable.px_ic_nav_home, R.drawable.px_ic_nav_memories, R.drawable.px_ic_nav_games, R.drawable.px_ic_nav_more};
    float[] xs = {260.5f, 180f, 99.5f, 19f};
    for (int i = 0; i < 4; i++) {
      ImageView ic = U.icon(this, icons[i], 0xFF8B84A6, 18.67f);
      nav.put(ic, xs[i] + (80.5f - 18.67f) / 2f, 9.7f, 18.67f, 18.67f);
      TextView lb = Px.text(this, navTitles[i], 9.7f, 0xFF8C85A9, Px.alex(this, 600), Gravity.CENTER);
      nav.put(lb, xs[i], 31f, 80.5f, 13f);
      navIconsV[i] = ic;
      navLabels[i] = lb;
      View hit = new View(this);
      final int idx = i;
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { show(idx); } });
      nav.put(hit, xs[i], 0f, 80.5f, 48.7f);
    }
  }

  private void show(int idx) {
    tab = idx;
    for (int i = 0; i < 4; i++) {
      int c = i == idx ? 0xFF4B2FD6 : 0xFF8B84A6;
      navIconsV[i].setColorFilter(c);
      navLabels[i].setTextColor(c);
      navLabels[i].setTypeface(Px.alex(this, 600));
    }
    if (heartsV != null) {
      float hv = 1f;
      if (idx == 1) hv = Store.get(this).memCount() == 0 ? 1f : 0.55f;
      else if (idx == 3) hv = 0.55f;
      heartsV.setIntensity(hv);
    }
    content.removeAllViews();
    View page;
    if (idx == 0) page = homePage();
    else if (idx == 1) page = memoriesPage();
    else if (idx == 2) page = gamesPage();
    else page = morePage();
    content.addView(page, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }

  // ---------- helpers ----------
  private int dp(float v) { return U.dp(this, v); }

  private TextView t(String s, float sp, int color, int w) {
    TextView v = U.text(this, s, sp, color, w);
    v.setGravity(Gravity.RIGHT);
    return v;
  }

  /** page header in the mock's own geometry: eyebrow, then the Uthmani title */
  private void header(LinearLayout c, String eyebrow, String title) {
    if (eyebrow != null && eyebrow.length() > 0) {
      TextView e = Px.text(this, eyebrow, 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT, 0f);
      c.addView(e, mp());
    } else {
      c.addView(U.space(this, 13), mp());
    }
    TextView tv = Px.text(this, title, 34f, 0xFF161132, Px.uth(this), Gravity.RIGHT, 0f);
    LinearLayout.LayoutParams p = mp();
    p.topMargin = dp(2);
    c.addView(tv, p);
    LinearLayout.LayoutParams gap = mp();
    gap.topMargin = dp(20);
    c.addView(U.space(this, 1), gap);
  }

  private LinearLayout.LayoutParams mp() {
    return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  private LinearLayout.LayoutParams mpGap(int gapDp) {
    LinearLayout.LayoutParams p = mp();
    p.topMargin = dp(gapDp);
    return p;
  }

  private ScrollView scroll(LinearLayout inner) {
    ScrollView sv = new ScrollView(this);
    sv.setFillViewport(true);
    sv.setClipToPadding(false);
    sv.addView(inner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return sv;
  }

  private LinearLayout pageCol() {
    LinearLayout c = U.col(this);
    c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    c.setPadding(dp(18), dp(26), dp(18), dp(26));
    return c;
  }

  private LinearLayout card(int color, int radius) {
    LinearLayout l = U.card(this, color, radius);
    l.setBackground(U.surface(color, radius, this));
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    l.setPadding(dp(16), dp(14), dp(16), dp(14));
    return l;
  }

  private int daysTogether() {
    return (int) J.daysBetween(Core.start(), J.today());
  }

  private int daysToBirthday() {
    try {
      Calendar now = J.parse(J.today());
      Calendar bd = J.parse(Core.bday());
      Calendar next = (Calendar) bd.clone();
      next.set(Calendar.YEAR, now.get(Calendar.YEAR));
      if (next.getTimeInMillis() < now.getTimeInMillis()) next.add(Calendar.YEAR, 1);
      return (int) ((next.getTimeInMillis() - now.getTimeInMillis()) / 86400000L);
    } catch (Throwable t) { return 0; }
  }

  private boolean unlocked(Store.Box b) {
    return b != null && J.parseTime(b.openAt).getTimeInMillis() <= J.now();
  }

  // ---------- home: pixel-faithful reproduction of toto-home-d-hearts.png ----------
  private TextView t(String s, float sp, int color, android.graphics.Typeface f, int g) {
    return Px.text(this, s, sp, color, f, g, 0f);
  }

  private TextView t(String s, float sp, int color, android.graphics.Typeface f, int g, float ls) {
    return Px.text(this, s, sp, color, f, g, ls);
  }

  /** one line in the spec's own box: shrinks instead of wrapping, so it never overlaps the next element */
  private void putTop(Px.Abs a, String txt, float sp, int color, android.graphics.Typeface f, float x, float y, float w, float h) {
    TextView v = Px.text(this, txt, sp, color, f, Gravity.RIGHT, 0f);
    v.setMaxLines(1);
    if (android.os.Build.VERSION.SDK_INT >= 26) {
      v.setAutoSizeTextTypeUniformWithConfiguration(8, Math.max(9, Math.round(sp)), 1, TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
    }
    a.put(v, x, y, w, h);
  }

  private View homePage() {
    Px.Abs a = new Px.Abs(this, 712f);
    int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    String hi = hour < 12 ? "صباح الخير يا توتو" : "مساء الخير يا توتو";

    a.put(t(J.arabicDate(J.today()), 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 17.3f, 31.3f, 325.3f, 13.3f);
    a.put(t(hi, 43f, 0xFF161132, Px.uth(this), Gravity.RIGHT), 17.3f, 39.4f, 325.3f, 58f);

    Px.ShadowView cardSh = new Px.ShadowView(this, 14.7f, .024f, 10f, 4f, 0f);
    float cm = cardSh.margin();
    a.put(cardSh, 17.3f - cm, 152.6f - cm, 325.3f + 2 * cm, 163.7f + 2 * cm);
    View card = new View(this);
    card.setBackground(new Px.CardBg(0x9EFFFFFF, 0xE6E9E1FA, 14.7f, 0f, 0f, 0f, 0f));
    a.put(card, 17.3f, 152.6f, 325.3f, 163.7f);
    a.put(t("بقالنا مع بعض", 18f, 0xFF5A5377, Px.uth(this), Gravity.RIGHT), 33f, 170.9f, 294f, 30.3f);
    a.put(t(String.valueOf(daysTogether()), 65.1f, 0xFF171233, Px.alex(this, 700), Gravity.RIGHT, -0.045f), 147.1f, 202.6f, 179.9f, 71f);
    a.put(t("يوم", 24.7f, 0xFF5A5377, Px.uth(this), Gravity.RIGHT), 118.2f, 231.9f, 23.6f, 41.7f);
    int rem = 365 - (daysTogether() % 365);
    a.put(new Px.Track(this, (daysTogether() % 365) / 365f), 33f, 281.6f, 294f, 1.3f);
    a.put(t("من " + J.shortDate(Core.start()) + " " + J.parse(Core.start()).get(Calendar.YEAR), 10.8f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 33f, 287f, 294f, 14f);
    a.put(t("فاضل " + rem + " يوم على " + ((daysTogether() / 365) + 1) + " سنين", 10.8f, 0xFF8D86A7, Px.alex(this, 500), Gravity.LEFT), 33f, 287f, 150f, 14f);

    Store.Box b = Store.get(this).boxFor(J.today());
    final boolean canOpen = b != null && unlocked(b);
    Px.ShadowView boxSh = new Px.ShadowView(this, 14.7f, .022f, 10f, 4f, 0f);
    float bm = boxSh.margin();
    a.put(boxSh, 17.3f - bm, 369.9f - bm, 325.3f + 2 * bm, 116.9f + 2 * bm);
    View box = new View(this);
    box.setBackground(new Px.CardBg(0xBDFFFFFF, 0xF2E9E1FA, 14.7f, 0f, 0f, 0f, 0f));
    a.put(box, 17.3f, 369.9f, 325.3f, 116.9f);
    View chip = new View(this);
    chip.setBackground(new Px.CardBg(0xFFF8F4FF, 0xFFE9E1FA, 8.7f, 0f, 0f, 0f, 0f));
    a.put(chip, 303f, 385.4f, 25.3f, 25.3f);
    a.put(U.icon(this, R.drawable.px_ic_box_gift, 0xFF6A47EE, 14), 308.7f, 391f, 14f, 14f);
    String pillTxt = b == null ? "مستنيك" : (unlocked(b) ? (b.openedAt > 0 ? "اتفتح" : "مستنيك") : "مقفول");
    View pill = new View(this);
    pill.setBackground(new Px.CardBg(0xF2F4EFFF, 0, 4.7f, 0f, 0f, 0f, 0f));
    a.put(pill, 31.7f, 389.7f, 46.8f, 16.7f);
    a.put(t(pillTxt, 8.7f, 0xFF5A3CD7, Px.alex(this, 600), Gravity.CENTER), 31.7f, 389.7f, 46.8f, 16.7f);
    a.put(t("صندوق النهاردة", 17.3f, 0xFF291F4F, Px.uth(this), Gravity.RIGHT), 212.1f, 383.5f, 84.9f, 29f);
    String sub;
    if (b == null) sub = "لسه مفيش صندوق النهاردة. بكرة الصبح هتلاقي حاجة مستنياك.";
    else if (unlocked(b)) sub = b.openedAt > 0 ? "اتفتح " + J.clock(b.openedAt) + " — تقدر تفتحه تاني" : "فيه رسالة من محمد مستنياك";
    else sub = "فيه رسالة وصوت من محمد، مستنيين تفتحيه";
    a.put(t(sub, 9.2f, 0xFF5A5377, Px.alex(this, 400), Gravity.RIGHT), 31.7f, 417.9f, 296.7f, 16.5f);
    View btn = new View(this);
    btn.setBackground(new Px.CardBg(0xEBEFE9FF, 0, 8.7f, 0f, 0f, 0f, 0f));
    btn.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        if (canOpen) openBox();
        else Toast.makeText(Home.this, "لسه مفيش صندوق، هيفتح بكرة " + J.time12(Core.open()), Toast.LENGTH_LONG).show();
      }
    });
    a.put(btn, 31.7f, 442.4f, 296.7f, 32f);
    a.put(t(b != null && b.openedAt > 0 ? "افتحيه تاني" : "افتحي الصندوق", 11.3f, 0xFF3E21B7, Px.alex(this, 700), Gravity.CENTER), 31.7f, 442.4f, 296.7f, 32f);

    float[] tx = {238.7f, 128f, 17.3f};
    int[] ticons = {R.drawable.px_ic_tile_memories, R.drawable.px_ic_tile_occasions, R.drawable.px_ic_tile_hearts};
    String[] ttitles = {"ذكرياتنا", "مناسباتنا", "قلوبكم"};
    String[] tvalues = {Store.get(this).memCount() + " صورة", J.shortDate(Core.bday()) + " الجاي", Core.hearts() + " قلب"};
    for (int i = 0; i < 3; i++) {
      Px.ShadowView tileSh = new Px.ShadowView(this, 12.7f, .020f, 10f, 4f, 0f);
      float tm = tileSh.margin();
      a.put(tileSh, tx[i] - tm, 540.4f - tm, 104f + 2 * tm, 79f + 2 * tm);
      View tile = new View(this);
      tile.setBackground(new Px.CardBg(0xA8FFFFFF, 0xE6E9E1FA, 12.7f, 0f, 0f, 0f, 0f));
      a.put(tile, tx[i], 540.4f, 104f, 79f);
      a.put(U.icon(this, ticons[i], 0xFF6A47EE, 16.67f), tx[i] + 104f - 9.7f - 16.67f, 554f, 16.67f, 16.67f);
      a.put(t(ttitles[i], 11f, 0xFF161132, Px.alex(this, 700), Gravity.RIGHT), tx[i] + 9.7f, 578f, 84.6f, 13.3f);
      a.put(t(tvalues[i], 10f, 0xFF8D86A8, Px.alex(this, 400), Gravity.RIGHT), tx[i] + 9.7f, 593.4f, 84.6f, 12.3f);
      if (i == 0) tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { show(1); } });
      if (i == 2) tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { heartsDialog(); } });
    }

    a.put(t("بكرة " + J.time12(Core.open()), 11f, 0xFF291F4F, Px.alex(this, 700), Gravity.RIGHT), 224.8f, 673f, 95.2f, 13.3f);
    Store.Box tb = Store.get(this).boxFor(tomorrow());
    a.put(t(tb != null ? "صندوق جديد مستنيك" : "لسه مفيش صندوق لبكرة", 9.7f, 0xFF7E769A, Px.alex(this, 400), Gravity.RIGHT), 224.8f, 687f, 95.2f, 11.7f);
    a.put(U.icon(this, R.drawable.px_ic_strip_clock, 0xFF8B84A6, 14.67f), 326.7f, 678.5f, 14.67f, 14.67f);

    ScrollView sv = new ScrollView(this);
    sv.setClipChildren(false);
    sv.setVerticalScrollBarEnabled(false);
    int insetTop = 0;
    try {
      android.view.WindowInsets wi = getWindow().getDecorView().getRootWindowInsets();
      if (wi != null) insetTop = wi.getSystemWindowInsetTop();
    } catch (Throwable e) { }
    sv.setPadding(0, Math.max(0, insetTop - dp(28)), 0, 0);
    sv.addView(a);
    return sv;
  }

  private LinearLayout.LayoutParams tileLp(int left, int right) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(94), 1f);
    p.leftMargin = dp(left);
    p.rightMargin = dp(right);
    return p;
  }

  private View square(int icon, String label, String value, final Runnable onClick) {
    LinearLayout l = U.card(this, U.TILE66, 13);
    l.setBackground(U.surface(U.TILE66, 13, this));
    U.shadow(l);
    l.setPadding(dp(8), dp(8), dp(8), dp(8));
    l.setGravity(Gravity.CENTER);
    l.addView(U.icon(this, icon, U.ACCENT_ICON, 19));
    TextView lb = t(label, 15f, U.INK, 700);
    lb.setGravity(Gravity.CENTER);
    lb.setMaxLines(1);
    if (android.os.Build.VERSION.SDK_INT >= 26) lb.setAutoSizeTextTypeUniformWithConfiguration(11, 15, 1, TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
    LinearLayout.LayoutParams llp = mp();
    llp.topMargin = dp(6);
    l.addView(lb, llp);
    TextView vv = t(value, 12f, U.INK3, 500);
    vv.setGravity(Gravity.CENTER);
    vv.setMaxLines(1);
    LinearLayout.LayoutParams vlp = mp();
    vlp.topMargin = dp(2);
    l.addView(vv, vlp);
    if (onClick != null) {
      l.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { onClick.run(); }
      });
    }
    return l;
  }

  private View tile(int icon, String title, String sub, final Runnable onClick) {
    LinearLayout l = card(U.CARD, 22);
    l.setGravity(Gravity.CENTER);
    LinearLayout iw = U.col(this);
    iw.setGravity(Gravity.CENTER);
    iw.setBackground(U.bg(U.SOFT, 12, this));
    iw.addView(U.icon(this, icon, U.PRIMARY, 18));
    l.addView(iw, U.lpm(this, 38, 38));
    TextView tt = t(title, 13.5f, U.INK, 700);
    tt.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams tlp = mp();
    tlp.topMargin = dp(8);
    l.addView(tt, tlp);
    TextView ss = t(sub, 11f, U.MUTED, 500);
    ss.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams slp = mp();
    slp.topMargin = dp(3);
    l.addView(ss, slp);
    if (onClick != null) l.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { onClick.run(); }
    });
    return l;
  }

  private String tomorrow() {
    Calendar c = Calendar.getInstance();
    c.add(Calendar.DAY_OF_MONTH, 1);
    return J.ymd(c);
  }

  private void heartsDialog() {
    LinearLayout c = pageCol();
    c.addView(t("قلوبكم", 18f, U.INK, 700), mp());
    c.addView(t(Core.hearts() + " قلب لحد دلوقتي", 13f, U.MUTED, 500), mpGap(4));
    final AlertDialog dlg = new AlertDialog.Builder(this).setView(c).setCancelable(true).create();
    TextView send = U.button(this, "ابعتيله قلب ♥", U.PRIMARY, Color.WHITE, new Runnable() {
      public void run() {
        try {
          JSONObject p = new JSONObject();
          p.put("n", 1);
          Net.publish("heart", p);
        } catch (Throwable t) { }
        Core.addHeart(1);
        Toast.makeText(Home.this, "قلبك وصل ♥", Toast.LENGTH_SHORT).show();
        dlg.dismiss();
        show(tab);
      }
    });
    c.addView(send, mpGap(14));
    dlg.show();
  }

  private void openBox() {
    startActivity(new Intent(this, BoxView.class));
  }

  // ---------- memories ----------
  private View memoriesPage() {
    List<Store.Mem> mems = Store.get(this).mems();
    boolean empty = mems.isEmpty();
    Px.Abs a = new Px.Abs(this, 712f);

    String eb = empty ? "صور وحكايات من محمد" : (mems.size() == 1 ? "صورة واحدة" : mems.size() + " صورة");
    a.put(t(eb, 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 17.3f, 31.3f, 325.3f, 13f);
    a.put(t("ذكرياتنا", 36.7f, 0xFF161132, Px.uth(this), Gravity.RIGHT), 17.3f, 44.3f, 325.3f, 54.3f);

    if (empty) {
      View chip = new View(this);
      chip.setBackground(new Px.CardBg(0xE6F8F4FF, 0, 36.65f, 0f, 0f, 0f, 0f));
      a.put(chip, 143.3f, 274.3f, 73.3f, 73.3f);
      a.put(U.icon(this, R.drawable.px_ic_tile_memories, 0xFF6A47EE, 26.7f), 166.6f, 291.3f, 26.7f, 26.7f);
      a.put(t("لسه مفيش ذكريات", 31f, 0xFF161132, Px.uth(this), Gravity.CENTER), 83.2f, 356f, 193.6f, 41f);
      a.put(t("أول صورة بتفتح الحكاية. ضيفي صورة وهتظهر هنا بتاريخها وقلوبها.", 11f, 0xFF5A5377, Px.alex(this, 400), Gravity.CENTER), 60f, 396f, 240f, 42f);
      View btn = new View(this);
      btn.setBackground(new Px.CardBg(0xEBEFE9FF, 0, 8.7f, 0f, 0f, 0f, 0f));
      btn.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) {
          Toast.makeText(Home.this, "الصور بتيجي من تطبيق محمد — قولي له يبعت أول صورة ♥", Toast.LENGTH_LONG).show();
        }
      });
      a.put(btn, 93.3f, 453.3f, 173.3f, 32f);
      a.put(t("ضيفي أول صورة", 11.3f, 0xFF3E21B7, Px.alex(this, 700), Gravity.CENTER), 93.3f, 459.3f, 173.3f, 32f);
    } else {
      View add = new View(this);
      add.setBackground(new Px.CardBg(0xF2EFE9FF, 0, 18.65f, 0f, 0f, 0f, 0f));
      add.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) {
          Toast.makeText(Home.this, "الصور بتيجي من تطبيق محمد", Toast.LENGTH_SHORT).show();
        }
      });
      a.put(add, 17.3f, 52.8f, 37.3f, 37.3f);
      a.put(U.icon(this, R.drawable.px_ic_plus, 0xFF3F22B8, 17f), 27.5f, 63f, 17f, 17f);

      float[] cx = {183.3f, 17.3f, 183.3f, 17.3f};
      float[] cy = {101.3f, 101.3f, 283.9f, 283.9f};
      for (int i = 0; i < mems.size() && i < 4; i++) {
        Store.Mem m = mems.get(i);
        final View cell = new View(this);
        cell.setBackground(new Px.CardBg(0xA8FFFFFF, 0xE6E9E1FA, 12.7f, .024f, 10f, 4f, 0f));
        a.put(cell, cx[i], cy[i], 159.3f, 159.3f);
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(U.SOFT);
        Img.load(iv, m.path, 720);
        a.put(iv, cx[i], cy[i], 159.3f, 159.3f);
        if (m.caption != null && m.caption.length() > 0) {
          a.put(t(m.caption, 9.7f, 0xFF8C86A7, Px.alex(this, 500), Gravity.RIGHT), cx[i], cy[i] + 164.6f, 159.3f, 11.3f);
        }
      }
    }

    ScrollView sv = new ScrollView(this);
    sv.setVerticalScrollBarEnabled(false);
    sv.setClipChildren(false);
    int ins = 0;
    try {
      android.view.WindowInsets wi = getWindow().getDecorView().getRootWindowInsets();
      if (wi != null) ins = wi.getSystemWindowInsetTop();
    } catch (Throwable t) { }
    sv.setPadding(0, Math.max(0, ins - dp(28)), 0, 0);
    sv.addView(a);
    return sv;
  }

  // ---------- games ----------
  private static final String[] QS = {
      "مين اللي بيحب التاني أكتر؟",
      "مين اللي بيصحي الأول؟",
      "مين اللي بيزعل أسرع؟",
      "مين اللي بيعمل أحلى أكل؟",
      "مين اللي بياخد وقت أطول في الرد؟",
      "لو سافرنا مكان واحد، مين اللي هينسى الشاحن؟",
      "مين اللي بيحب يشوف التاني وهو نايم؟",
      "مين اللي هيقول كلمة حلوة الأول في الصبح؟"
  };

  private String questionFor(String ymd) {
    int i = (int) (Math.abs(J.daysBetween("2024-01-01", ymd)) % QS.length);
    return QS[i];
  }

  private String questionOfDay() {
    int i = (int) (Math.abs(J.daysBetween("2024-01-01", J.today())) % QS.length);
    return QS[i];
  }

  private View gamesPage() {
    Px.Abs a = new Px.Abs(this, 712f);
    final String q = questionOfDay();
    String qid = J.today();
    String him = Core.get("ans_" + qid + "_him", "");
    String her = Core.get("ans_" + qid + "_her", "");

    a.put(t("نتسلى", 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 17.3f, 31.3f, 325.3f, 13f);
    a.put(t("ألعاب", 36.7f, 0xFF161132, Px.uth(this), Gravity.RIGHT), 17.3f, 44.3f, 325.3f, 54.3f);

    Px.ShadowView qs = new Px.ShadowView(this, 14.7f, .028f, 10f, 4f, 0f);
    float m = qs.margin();
    a.put(qs, 17.3f - m, 109.9f - m, 325.3f + 2 * m, 195.5f + 2 * m);
    View box = new View(this);
    box.setBackground(new Px.CardBg(0xBDFFFFFF, 0xF2E9E1FA, 14.7f, 0f, 0f, 0f, 0f));
    a.put(box, 17.3f, 109.9f, 325.3f, 195.5f);

    View chip = new View(this);
    chip.setBackground(new Px.CardBg(0xE6F8F4FF, 0xFFE9E1FA, 8.7f, 0f, 0f, 0f, 0f));
    a.put(chip, 303f, 123.6f, 25.3f, 25.3f);
    a.put(U.icon(this, R.drawable.px_ic_tile_hearts, 0xFF6A47EE, 14f), 308.7f, 129.3f, 14f, 14f);
    putTop(a, "سؤال النهاردة", 17.3f, 0xFF291F4F, Px.uth(this), 150f, 126.3f, 147f, 25.3f);
    View pill = new View(this);
    pill.setBackground(new Px.CardBg(0xF2F4EFFF, 0, 4.7f, 0f, 0f, 0f, 0f));
    a.put(pill, 31.7f, 128.3f, 59.2f, 16f);
    a.put(t(her.length() > 0 ? "جاوبتي" : "لسه مفتوح", 8.7f, 0xFF5A3CD8, Px.alex(this, 600), Gravity.CENTER), 31.7f, 128.3f, 59.2f, 16f);
    putTop(a, q, 21.3f, 0xFF161132, Px.uth(this), 31.7f, 157.6f, 296.7f, 34.1f);

    View av1 = new View(this);
    av1.setBackground(new Px.CardBg(0xF2EFE9FF, 0, 12f, 0f, 0f, 0f, 0f));
    a.put(av1, 304.3f, 198.4f, 24f, 24f);
    a.put(t("م", 10f, 0xFF3F22B8, Px.alex(this, 700), Gravity.CENTER), 304.3f, 198.4f, 24f, 24f);
    putTop(a, "محمد جاوب", 11f, 0xFF171233, Px.alex(this, 600), 200f, 203.9f, 97f, 13f);
    a.put(t(him.length() > 0 ? "خلص" : "مستنيك", 9f, 0xFF8D87A8, Px.alex(this, 400), Gravity.RIGHT), 31.7f, 205.2f, 40f, 10.3f);

    View av2 = new View(this);
    av2.setBackground(new Px.CardBg(0xF2EFE9FF, 0, 12f, 0f, 0f, 0f, 0f));
    a.put(av2, 304.3f, 230.6f, 24f, 24f);
    a.put(t("ت", 10f, 0xFF3F22B8, Px.alex(this, 700), Gravity.CENTER), 304.3f, 230.6f, 24f, 24f);
    putTop(a, "توتو لسه", 11f, 0xFF171233, Px.alex(this, 600), 200f, 234.6f, 97f, 13f);
    a.put(t(her.length() > 0 ? "خلص" : "مستنيك", 9f, 0xFF8D87A8, Px.alex(this, 400), Gravity.RIGHT), 31.7f, 235.9f, 40f, 10.3f);

    View btn = new View(this);
    btn.setBackground(new Px.CardBg(0xEBEFE9FF, 0, 8.7f, 0f, 0f, 0f, 0f));
    btn.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { answerDialog(); }
    });
    a.put(btn, 31.7f, 261.1f, 296.7f, 32f);
    a.put(t(her.length() > 0 ? "غيّري إجابتك" : "جاوبي", 11.3f, 0xFF3E21B8, Px.alex(this, 700), Gravity.CENTER), 31.7f, 261.1f, 296.7f, 32f);

    float[] tx = {183.3f, 17.3f};
    String[] tt = {"ذاكرة بصورنا", "لعبة القلوب"};
    String[] tv = {Store.get(this).memCount() + " صورة", Core.hearts() + " قلب"};
    int[] ti = {R.drawable.px_ic_tile_memories, R.drawable.px_ic_tile_hearts};
    for (int i = 0; i < 2; i++) {
      Px.ShadowView ts = new Px.ShadowView(this, 12.7f, .024f, 10f, 4f, 0f);
      float tm = ts.margin();
      a.put(ts, tx[i] - tm, 316.7f - tm, 159.3f + 2 * tm, 78f + 2 * tm);
      View tile = new View(this);
      tile.setBackground(new Px.CardBg(0xA8FFFFFF, 0xE6E9E1FA, 12.7f, 0f, 0f, 0f, 0f));
      a.put(tile, tx[i], 316.7f, 159.3f, 78f);
      a.put(U.icon(this, ti[i], 0xFF6A47EE, 16.67f), tx[i] + 159.3f - 9.7f - 16.67f, 330f, 16.67f, 16.67f);
      a.put(t(tt[i], 11f, 0xFF171233, Px.alex(this, 700), Gravity.RIGHT), tx[i] + 9.7f, 354.4f, 139.9f, 13f);
      a.put(t(tv[i], 10f, 0xFF8E87A8, Px.alex(this, 400), Gravity.RIGHT), tx[i] + 9.7f, 369.4f, 139.9f, 11.7f);
    }

    a.put(t("سؤال امبارح", 9.7f, 0xFF8D87A8, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 406.1f, 322.7f, 11.3f);
    String yid = yesterday();
    String yhim = Core.get("ans_" + yid + "_him", "");
    String yher = Core.get("ans_" + yid + "_her", "");
    putTop(a, questionFor(yid), 11.7f, 0xFF171233, Px.alex(this, 600), 130f, 434.1f, 211.3f, 13.3f);
    String line = (yhim.length() > 0 || yher.length() > 0)
        ? ("محمد: " + (yhim.length() > 0 ? yhim : "—") + " · توتو: " + (yher.length() > 0 ? yher : "—"))
        : "لسه محدش جاوب";
    putTop(a, line, 9.7f, 0xFF171233, Px.alex(this, 400), 130f, 450.7f, 211.3f, 11.3f);
    View yp = new View(this);
    yp.setBackground(new Px.CardBg(0xF2F4EFFF, 0, 4.7f, 0f, 0f, 0f, 0f));
    a.put(yp, 18.7f, 434.1f, 42.6f, 16f);
    a.put(t(yhim.length() > 0 && yher.length() > 0 ? "اتفقتوا" : "مختلفين", 8.7f, 0xFF5A3CD7, Px.alex(this, 600), Gravity.CENTER), 18.7f, 434.1f, 42.6f, 16f);

    putTop(a, "آخر مرة " + (Core.get("lastPlay", "").length() > 0 ? Core.get("lastPlay", "") : "امبارح 9:30 م"), 11f, 0xFF291F4F, Px.alex(this, 700), 140f, 673.3f, 180f, 13f);
    putTop(a, "اتفقتوا على السؤال", 9.7f, 0xFF8C85A7, Px.alex(this, 400), 140f, 687f, 180f, 11.3f);
    a.put(U.icon(this, R.drawable.px_ic_strip_clock, 0xFF8B84A6, 14.67f), 326.7f, 678.5f, 14.67f, 14.67f);

    ScrollView sv = new ScrollView(this);
    sv.setVerticalScrollBarEnabled(false);
    sv.setClipChildren(false);
    int ins = 0;
    try {
      android.view.WindowInsets wi = getWindow().getDecorView().getRootWindowInsets();
      if (wi != null) ins = wi.getSystemWindowInsetTop();
    } catch (Throwable t) { }
    sv.setPadding(0, Math.max(0, ins - dp(28)), 0, 0);
    sv.addView(a);
    return sv;
  }

  private String yesterday() {
    Calendar c = Calendar.getInstance();
    c.add(Calendar.DAY_OF_MONTH, -1);
    return J.ymd(c);
  }

  private void answerDialog() {
    LinearLayout c = U.col(this);
    c.setPadding(dp(18), dp(8), dp(18), dp(4));
    final EditText in = field("اكتبي إجابتك...");
    in.setText(draft);
    c.addView(in, mp());
    final AlertDialog dlg = new AlertDialog.Builder(this).setView(c).setCancelable(true).create();
    TextView send = U.softButton(this, "ابعتي", null);
    send.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        String txt = in.getText().toString().trim();
        if (txt.length() == 0) return;
        draft = "";
        try {
          JSONObject p = new JSONObject();
          p.put("q", J.today());
          p.put("who", "her");
          p.put("text", txt);
          Net.publish("answer", p);
        } catch (Throwable t) { }
        Core.set("ans_" + J.today() + "_her", txt);
        Toast.makeText(Home.this, "إجابتك وصلت ♥", Toast.LENGTH_SHORT).show();
        dlg.dismiss();
        show(2);
      }
    });
    LinearLayout.LayoutParams blp = mp();
    blp.topMargin = dp(10);
    c.addView(send, blp);
    dlg.show();
  }

  private void mrow(Px.Abs a, float y, int icon, String label, String value, final Runnable onClick) {
    float h = 42.7f;
    a.put(U.icon(this, icon, 0xFF6A47EE, 16.67f), 324.5f, y + 13.3f, 16.67f, 16.67f);
    TextView lb = t(label, 11.7f, 0xFF161132, Px.alex(this, 600), Gravity.RIGHT);
    lb.setGravity(Gravity.RIGHT | Gravity.TOP);
    lb.setMaxLines(1);
    a.put(lb, 100f, y + 14.4f, 217.3f, 22f);
    if (value != null && value.length() > 0) {
      TextView vv = t(value, 10f, 0xFF8C86A7, Px.alex(this, 400), Gravity.LEFT);
      vv.setGravity(Gravity.LEFT | Gravity.TOP);
      vv.setMaxLines(1);
      a.put(vv, 42.7f, y + 15.3f, 100f, 18f);
      a.put(U.icon(this, R.drawable.px_ic_rowchev, 0xFF6A47EE, 10f), 21.8f, y + 16.6f, 10f, 10f);
    } else {
      float w = lb.getPaint().measureText(label) / getResources().getDisplayMetrics().density;
      a.put(U.icon(this, R.drawable.px_ic_rowchev, 0xFF6A47EE, 10f), 317.3f - w - 18.7f, y + 16.6f, 10f, 10f);
    }
    View div = new View(this);
    div.setBackgroundColor(0xFFEDE8F9);
    a.put(div, 17.3f, y + h - 0.33f, 325.3f, 0.33f);
    if (onClick != null) {
      View hit = new View(this);
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
      a.put(hit, 17.3f, y, 325.3f, h);
    }
  }

  private void say(String title, String body) {
    try {
      AlertDialog.Builder b = new AlertDialog.Builder(this);
      b.setTitle(title);
      b.setMessage(body);
      b.setPositiveButton("تمام", null);
      AlertDialog d = b.create();
      d.show();
      try { d.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    } catch (Throwable t) { }
  }

  private View morePage() {
    Px.Abs a = new Px.Abs(this, 712f);
    a.put(t("كل حاجة", 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 17.3f, 31.3f, 325.3f, 13f);
    a.put(t("المزيد", 36.7f, 0xFF161132, Px.uth(this), Gravity.RIGHT), 17.3f, 44.3f, 325.3f, 54.3f);

    a.put(t("الحساب", 9.7f, 0xFF8C86A7, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 109.9f, 322.7f, 11.3f);
    mrow(a, 126.6f, R.drawable.px_ic_user, "بروفايلي", "توتو", new Runnable() {
      public void run() {
        say("بروفايلي", "توتو\nبقالنا مع بعض " + daysTogether() + " يوم\nعيد ميلادك " + J.shortDate(Core.bday()) + " — بعد " + daysToBirthday() + " يوم");
      }
    });
    mrow(a, 169.3f, R.drawable.px_ic_tile_hearts, "قلوبكم", String.format("%,d", Core.hearts()), new Runnable() {
      public void run() { heartsDialog(); }
    });
    mrow(a, 212f, R.drawable.px_ic_box_gift, "مناسباتنا", J.shortDate(Core.start()), new Runnable() {
      public void run() {
        say("مناسباتنا", "بدايتنا " + J.shortDate(Core.start()) + " " + Core.start().substring(0, 4) + "\nبقالنا " + daysTogether() + " يوم\nعيد ميلادك " + J.shortDate(Core.bday()) + " — بعد " + daysToBirthday() + " يوم\nالصندوق بيفتح " + J.time12(Core.open()));
      }
    });

    a.put(t("التطبيق", 9.7f, 0xFF8C86A7, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 266.9f, 322.7f, 11.3f);
    mrow(a, 281.6f, R.drawable.px_ic_bell, "الإشعارات", "", new Runnable() {
      public void run() {
        boolean on = Core.get("notifOn", "1").equals("1");
        Core.set("notifOn", on ? "0" : "1");
        Toast.makeText(Home.this, on ? "الإشعارات اتقفلت" : "الإشعارات شغالة", Toast.LENGTH_SHORT).show();
        show(3);
      }
    });
    mrow(a, 324.3f, R.drawable.px_ic_music, "الأصوات", "", new Runnable() {
      public void run() {
        boolean on = Core.get("sndOn", "1").equals("1");
        Core.set("sndOn", on ? "0" : "1");
        Toast.makeText(Home.this, on ? "الأصوات اتقفلت" : "الأصوات شغالة", Toast.LENGTH_SHORT).show();
        show(3);
      }
    });
    mrow(a, 367f, R.drawable.px_ic_lock, "الخصوصية", "", new Runnable() {
      public void run() {
        say("الخصوصية", "صوركم وذكرياتكم على تليفونك.\nاللي بيتبعت بينكم: القلوب، الرسايل، وإجابة سؤال اليوم بس.");
      }
    });
    mrow(a, 409.7f, R.drawable.px_ic_user, "اللغة", "العربية", new Runnable() {
      public void run() { Toast.makeText(Home.this, "التطبيق عربي بس", Toast.LENGTH_SHORT).show(); }
    });
    mrow(a, 452.4f, R.drawable.px_ic_spark, "عن توتو", U.appVer(this), new Runnable() {
      public void run() { checkUpdate(); }
    });

    a.put(t("توتو " + U.appVer(this) + " · اتعمل بحب", 9.7f, 0xFF8C86A7, Px.alex(this, 400), Gravity.CENTER), 17.3f, 685f, 325.3f, 16f);

    ScrollView sv = new ScrollView(this);
    sv.setVerticalScrollBarEnabled(false);
    sv.setClipChildren(false);
    int ins = 0;
    try {
      android.view.WindowInsets wi = getWindow().getDecorView().getRootWindowInsets();
      if (wi != null) ins = wi.getSystemWindowInsetTop();
    } catch (Throwable t) { }
    sv.setPadding(0, Math.max(0, ins - dp(28)), 0, 0);
    sv.addView(a);
    return sv;
  }

  private View divider() {
    View v = new View(this);
    v.setBackgroundColor(U.LINE);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
    p.leftMargin = dp(16);
    p.rightMargin = dp(16);
    v.setLayoutParams(p);
    return v;
  }

  private View rowItem(int icon, String title, String value, final Runnable onClick) {
    LinearLayout r = U.row(this);
    r.setPadding(dp(16), dp(14), dp(16), dp(14));
    LinearLayout iw = U.col(this);
    iw.setGravity(Gravity.CENTER);
    iw.setBackground(U.bg(U.SOFT, 12, this));
    iw.addView(U.icon(this, icon, U.PRIMARY, 17));
    r.addView(iw, U.lpm(this, 36, 36));
    LinearLayout tx = U.col(this);
    tx.addView(t(title, 14f, U.INK, 600), mp());
    if (value != null && value.length() > 0) tx.addView(t(value, 11.5f, U.MUTED, 500), mp());
    LinearLayout.LayoutParams tlp = U.lpw(1);
    tlp.rightMargin = dp(10);
    r.addView(tx, tlp);
    if (onClick != null) {
      r.addView(U.icon(this, R.drawable.ic_back, 0xFFB9B3CE, 16), U.wrap());
      r.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { onClick.run(); }
      });
    }
    return r;
  }

  private EditText field(String hint) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setTextSize(14);
    e.setTypeface(U.font(this, 500));
    e.setTextColor(U.INK);
    e.setHintTextColor(0xFFA9A3C2);
    e.setBackground(U.bgStroke(U.PAPER, U.LINE, 14, 1, this));
    e.setPadding(dp(14), dp(12), dp(14), dp(12));
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    e.setGravity(Gravity.RIGHT);
    e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    return e;
  }

  private void checkUpdate() {
    Toast.makeText(this, "بنتأكد من التحديث...", Toast.LENGTH_SHORT).show();
    Update.check(this, new Update.Cb() {
      public void done(final boolean newer, final int ver, final String url) {
        runOnUiThread(new Runnable() { public void run() { updateUi(newer, ver, url); } });
      }
    });
  }

  private void updateUi(boolean newer, int ver, final String url) {
    {
        if (!newer || url.length() == 0) {
          Toast.makeText(Home.this, "إنت على آخر إصدار", Toast.LENGTH_SHORT).show();
          return;
        }
        new AlertDialog.Builder(Home.this)
            .setTitle("تحديث جديد")
            .setMessage("الإصدار " + ver + " جاهز. تحمّله وتثبّته؟")
            .setPositiveButton("تحميل", new android.content.DialogInterface.OnClickListener() {
              public void onClick(android.content.DialogInterface d, int w) { Update.open(Home.this, url); }
            })
            .setNegativeButton("بعدين", null)
            .show();
    }
  }
}
