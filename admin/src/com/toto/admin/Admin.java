package com.toto.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import com.toto.core.*;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import java.util.List;

public class Admin extends Activity {
  private static final int REQ_BOX_PHOTO = 11;
  private static final int REQ_MEM_PHOTO = 12;
  private static final int REQ_AUDIO = 13;

  private LinearLayout content;
  private Px.Abs nav;
  private EditText boxField;
  private TextView[] navLabels = new TextView[4];
  private ImageView[] navIconsV = new ImageView[4];
  private int tab = 0;
  private int kind = 0; // 0 text, 1 photo, 2 voice
  private String draftText = "";
  private String pendingMedia = "";
  private String memCaption = "";
  private String pendingMem = "";
  private MediaRecorder rec;
  private boolean recording = false;
  private File recFile;

  private final Runnable refresh = new Runnable() { public void run() { show(tab); } };

  private boolean failed = false;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { boot(); } catch (Throwable t) { failed = true; setContentView(U.crashView(this, t)); }
  }

  private void boot() {
    Core.init(getApplicationContext(), false);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    Notif.channels(this);
    Sync.setIcon(R.drawable.ic_heart);
    FrameLayout frame = new FrameLayout(this);
    frame.addView(new Px.Wash(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    frame.addView(new Px.Hearts(this, 0.5f), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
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

  protected void onResume() { super.onResume(); if (failed) return; Core.onChange(refresh); show(tab); }
  protected void onPause() { super.onPause(); Core.offChange(refresh); }

  private void askPermission() {
    try {
      if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS", "android.permission.RECORD_AUDIO"}, 12);
      } else if (checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 13);
      }
    } catch (Throwable t) { }
  }

  private int dp(float v) { return U.dp(this, v); }
  private LinearLayout.LayoutParams mp() { return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); }
  private LinearLayout.LayoutParams mpGap(int g) { LinearLayout.LayoutParams p = mp(); p.topMargin = dp(g); return p; }

  private TextView t(String s, float sp, int color, int w) {
    TextView v = U.text(this, s, sp, color, w);
    v.setGravity(Gravity.RIGHT);
    return v;
  }

  private void buildNav() {
    nav.removeAllViews();
    View bar = new View(this);
    bar.setBackground(new Px.NavBg());
    nav.put(bar, 10f, 0f, 340f, 48.7f);
    String[] titles = {"الصناديق", "الرسائل", "الصور", "الإعدادات"};
    int[] icons = {R.drawable.px_ic_box_gift, R.drawable.px_ic_bell, R.drawable.px_ic_nav_memories, R.drawable.px_ic_settings};
    float[] xs = {260.5f, 180f, 99.5f, 19f};
    for (int i = 0; i < 4; i++) {
      ImageView ic = U.icon(this, icons[i], 0xFF8B84A6, 18.67f);
      nav.put(ic, xs[i] + (80.5f - 18.67f) / 2f, 9.7f, 18.67f, 18.67f);
      TextView lb = Px.text(this, titles[i], 9.7f, 0xFF8C85A9, Px.alex(this, 600), Gravity.CENTER);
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
    content.removeAllViews();
    View page;
    if (idx == 0) page = boxesPage();
    else if (idx == 1) page = notifPage();
    else if (idx == 2) page = memPage();
    else page = settingsPage();
    content.addView(page, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }

  private ScrollView scroll(LinearLayout inner) {
    ScrollView sv = new ScrollView(this);
    sv.setFillViewport(true);
    sv.addView(inner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return sv;
  }

  private LinearLayout pageCol() {
    LinearLayout c = U.col(this);
    c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    c.setPadding(dp(18), dp(16), dp(18), dp(24));
    return c;
  }

  private LinearLayout card(int color, int radius) {
    LinearLayout l = U.card(this, color, radius);
    l.setBackground(U.surface(color, radius, this));
    l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    l.setPadding(dp(18), dp(16), dp(18), dp(16));
    return l;
  }

  private String tomorrow() {
    Calendar c = Calendar.getInstance();
    c.add(Calendar.DAY_OF_MONTH, 1);
    return J.ymd(c);
  }

  private boolean beforeOpenToday() {
    return J.parseTime(Core.open()).getTimeInMillis() > J.now();
  }

  // ---------- pixel helpers ----------
  private void pheader(Px.Abs a, String title) {
    a.put(Px.text(this, "لوحة التحكم", 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.RIGHT), 17.3f, 31.3f, 325.3f, 13f);
    a.put(Px.text(this, title, 36.7f, 0xFF161132, Px.uth(this), Gravity.RIGHT), 17.3f, 44.3f, 325.3f, 54.3f);
  }

  private ScrollView pscroll(Px.Abs a) {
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

  private View pcard(Px.Abs a, float x, float y, float w, float h, float r, int fill, int stroke) {
    View v = new View(this);
    v.setBackground(new Px.CardBg(fill, stroke, r, 0f, 0f, 0f, 0f));
    a.put(v, x, y, w, h);
    return v;
  }

  private EditText pfield(Px.Abs a, float x, float y, float w, float h, String hint, int icon, final Runnable onIcon) {
    pcard(a, x, y, w, h, 8.7f, 0xE6F8F4FF, 0xFFE9E1FA);
    EditText e = new EditText(this);
    e.setTextColor(0xFF171233);
    e.setTextSize(11f);
    e.setTypeface(Px.alex(this, 400));
    e.setBackground(null);
    e.setPadding(0, 0, 0, 0);
    e.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    e.setMaxLines(1);
    e.setInputType(InputType.TYPE_CLASS_TEXT);
    float tw = w - (icon == 0 ? 17.4f : 35f);
    a.put(e, x + 8.7f, y, tw, h);
    final TextView ph = Px.text(this, hint, 11f, 0xFF8C86A7, Px.alex(this, 400), Gravity.RIGHT);
    a.put(ph, x + 8.7f, y, tw, h);
    e.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a1, int a2, int a3) { }
      public void onTextChanged(CharSequence s, int a1, int a2, int a3) { }
      public void afterTextChanged(android.text.Editable s) { ph.setVisibility(s.length() == 0 ? View.VISIBLE : View.GONE); }
    });
    if (icon != 0) {
      View ic = U.icon(this, icon, 0xFF6A47EE, 14.67f);
      if (onIcon != null) ic.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onIcon.run(); } });
      a.put(ic, x + 9f, y + (h - 14.67f) / 2f, 14.67f, 14.67f);
    }
    return e;
  }

  private void ppill(Px.Abs a, float x, float y, float w, String label, int fill, int color) {
    View v = new View(this);
    v.setBackground(new Px.CardBg(fill, 0, 4.7f, 0f, 0f, 0f, 0f));
    a.put(v, x, y, w, 16f);
    a.put(Px.text(this, label, 8.7f, color, Px.alex(this, 600), Gravity.CENTER), x, y, w, 16f);
  }

  private String boxMeta(Store.Box b) {
    boolean empty = (b.body == null || b.body.length() == 0) && (b.media == null || b.media.length() == 0);
    if (empty) return "لسه فاضي";
    String k = "رسالة";
    if ("photo".equals(b.kind)) k = "صورة";
    else if ("voice".equals(b.kind)) k = "صوت";
    String t = b.openAt != null && b.openAt.length() > 0 ? J.time12(b.openAt) : J.time12(Core.open());
    return k + " · " + t + " الصبح";
  }

  // ---------- boxes ----------
  private View boxesPage() {
    Px.Abs a = new Px.Abs(this, 712f);
    pheader(a, "الصندوق");
    pcard(a, 17.3f, 109.9f, 325.3f, 204f, 14.7f, 0xBDFFFFFF, 0xF2E9E1FA);

    pcard(a, 31.7f, 125.6f, 296.7f, 32.7f, 8.7f, 0xE6F8F4FF, 0);
    String[] names = {"رسالة", "صورة", "صوت"};
    float[] sx = {230.1f, 132.5f, 34.9f};
    for (int i = 0; i < 3; i++) {
      final int k = i;
      if (kind == i) pcard(a, sx[i], 128.9f, 94.9f, 26f, 6f, 0xFFFFFFFF, 0xFFE3D8FB);
      a.put(Px.text(this, names[i], 10.3f, kind == i ? 0xFF3F22B8 : 0xFF6E6690, Px.alex(this, 600), Gravity.CENTER), sx[i], 128.9f, 94.9f, 26f);
      View hit = new View(this);
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { kind = k; show(0); } });
      a.put(hit, sx[i], 128.9f, 94.9f, 26f);
    }

    boxField = null;
    if (kind == 0) {
      boxField = pfield(a, 31.7f, 166.9f, 296.7f, 34f, "اكتب رسالتها…", R.drawable.px_ic_mic, new Runnable() {
        public void run() { kind = 2; show(0); }
      });
      boxField.setText(draftText);
      boxField.addTextChangedListener(new android.text.TextWatcher() {
        public void beforeTextChanged(CharSequence s, int a1, int a2, int a3) { }
        public void onTextChanged(CharSequence s, int a1, int a2, int a3) { }
        public void afterTextChanged(android.text.Editable e) { draftText = e.toString(); }
      });
    } else if (kind == 1) {
      pcard(a, 31.7f, 166.9f, 296.7f, 34f, 8.7f, 0xE6F8F4FF, 0xFFE9E1FA);
      a.put(Px.text(this, pendingMedia.length() > 0 ? "الصورة جاهزة ✓" : "اختار صورة من معرضك", 11f, pendingMedia.length() > 0 ? 0xFF3F22B8 : 0xFF8C86A7, Px.alex(this, 400), Gravity.RIGHT), 40.4f, 166.9f, 279f, 34f);
      View hit = new View(this);
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pickPhoto(REQ_BOX_PHOTO); } });
      a.put(hit, 31.7f, 166.9f, 296.7f, 34f);
      a.put(U.icon(this, R.drawable.px_ic_plus, 0xFF6A47EE, 14.67f), 40.7f, 176.6f, 14.67f, 14.67f);
    } else {
      pcard(a, 31.7f, 166.9f, 296.7f, 34f, 8.7f, 0xE6F8F4FF, 0xFFE9E1FA);
      a.put(Px.text(this, recording ? "بسجّل... دوس تاني عشان توقف" : (pendingMedia.length() > 0 ? "التسجيل جاهز ✓" : "سجّل رسالة صوتية"), 11f, recording ? 0xFFC0392B : 0xFF8C86A7, Px.alex(this, 400), Gravity.RIGHT), 40.4f, 166.9f, 279f, 34f);
      View hit = new View(this);
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggleRec(); } });
      a.put(hit, 31.7f, 166.9f, 296.7f, 34f);
      a.put(U.icon(this, R.drawable.px_ic_mic, recording ? 0xFFC0392B : 0xFF6A47EE, 14.67f), 40.7f, 176.6f, 14.67f, 14.67f);
    }

    a.put(U.icon(this, R.drawable.px_ic_strip_clock, 0xFF8B84A6, 14.67f), 313.7f, 209.1f, 14.67f, 14.67f);
    a.put(Px.text(this, "يتفتح الصبح " + J.time12(Core.open()), 10.3f, 0xFF5A5377, Px.alex(this, 400), Gravity.RIGHT), 140f, 208.9f, 168f, 14.7f);
    a.put(U.icon(this, R.drawable.px_ic_chev, 0xFFC6BEE0, 10f), 33f, 211.4f, 10f, 10f);
    View srow = new View(this);
    srow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pickTime(); } });
    a.put(srow, 31.7f, 206f, 296.7f, 22f);

    View b1 = new View(this);
    b1.setBackground(new Px.CardBg(0xEBEFE9FF, 0, 8.7f, 0f, 0f, 0f, 0f));
    b1.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { publishBox(false); } });
    a.put(b1, 31.7f, 231.6f, 296.7f, 32f);
    a.put(Px.text(this, "حطها في صندوق بكرة", 11.3f, 0xFF3E21B8, Px.alex(this, 700), Gravity.CENTER), 31.7f, 231.6f, 296.7f, 32f);

    View b2 = new View(this);
    b2.setBackground(new Px.CardBg(0xB8FFFFFF, 0, 8.7f, 0f, 0f, 0f, 0f));
    b2.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        String txt = boxField != null ? boxField.getText().toString().trim() : "";
        if (txt.length() == 0) { Toast.makeText(Admin.this, "اكتب حاجة الأول", Toast.LENGTH_SHORT).show(); return; }
        draftText = "";
        sendNotif(txt);
      }
    });
    a.put(b2, 31.7f, 269.6f, 296.7f, 32f);
    a.put(Px.text(this, "إشعار فوري", 11.3f, 0xFF3E21B8, Px.alex(this, 700), Gravity.CENTER), 31.7f, 269.6f, 296.7f, 32f);

    a.put(Px.text(this, "الصناديق الجاية", 9.7f, 0xFF8C86A7, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 325.3f, 322.7f, 11.3f);
    List<Store.Box> list = Store.get(this).upcoming(J.today());
    for (int i = 0; i < 4 && i < list.size(); i++) {
      Store.Box b = list.get(i);
      float y = 341.9f + i * 51f;
      a.put(Px.text(this, J.arabicDate(b.date), 11.7f, 0xFF161132, Px.alex(this, 600), Gravity.RIGHT), 223.8f, y + 11.4f, 117.6f, 13.3f);
      a.put(Px.text(this, boxMeta(b), 9.7f, 0xFF8C86A7, Px.alex(this, 400), Gravity.RIGHT), 223.8f, y + 28f, 117.6f, 11.3f);
      boolean empty = (b.body == null || b.body.length() == 0) && (b.media == null || b.media.length() == 0);
      if (b.openedAt > 0) ppill(a, 18.7f, y + 11.4f, 41.5f, "اتفتح", 0xF2F0EEF8, 0xFF8C86A7);
      else if (empty) ppill(a, 18.7f, y + 11.4f, 38.1f, "فاضي", 0xE6F0EEF8, 0xFF8C86A7);
      else ppill(a, 18.7f, y + 11.4f, 41.5f, "مجدول", 0xF2F4EFFF, 0xFF5A3CD8);
    }
    return pscroll(a);
  }

  private void publishBox(final boolean today) {
    final String text;
    if (kind == 0) {
      text = draftText;
      if (text.trim().length() == 0) { Toast.makeText(this, "اكتب الرسالة الأول", Toast.LENGTH_SHORT).show(); return; }
    } else {
      if (pendingMedia.length() == 0) { Toast.makeText(this, "اختار حاجة الأول", Toast.LENGTH_SHORT).show(); return; }
      text = draftText;
    }
    Toast.makeText(this, "بنبعتها...", Toast.LENGTH_SHORT).show();
    final String date = today ? J.today() : tomorrow();
    new Thread(new Runnable() {
      public void run() {
        String media = "";
        if (pendingMedia.length() > 0) {
          File f = new File(pendingMedia);
          media = Net.upload(f, f.getName());
          if (media == null || media.length() == 0) {
            runOnUiThread(new Runnable() {
              public void run() { Toast.makeText(Admin.this, "الصورة/الصوت مش اترفع، جرّب تاني (اتأكد من النت)", Toast.LENGTH_LONG).show(); }
            });
            return;
          }
        }
        try {
          JSONObject p = new JSONObject();
          p.put("date", date);
          p.put("kind", kind == 0 ? "text" : (kind == 1 ? "photo" : "voice"));
          p.put("body", text);
          p.put("media", media == null ? "" : media);
          p.put("openAt", Core.open());
          Net.publish("box", p);
          Store.Box b = new Store.Box();
          b.id = "local-" + System.currentTimeMillis();
          b.date = date;
          b.kind = kind == 0 ? "text" : (kind == 1 ? "photo" : "voice");
          b.body = text;
          b.media = media == null ? "" : media;
          b.openAt = Core.open();
          b.ts = J.now();
          Store.get(Admin.this).saveBox(b);
        } catch (Throwable t) { }
        runOnUiThread(new Runnable() {
          public void run() {
            draftText = "";
            pendingMedia = "";
            kind = 0;
            Toast.makeText(Admin.this, "الصندوق اتجهّز ♥", Toast.LENGTH_SHORT).show();
            show(0);
          }
        });
      }
    }).start();
  }

  // ---------- notifications ----------
  private View notifPage() {
    Px.Abs a = new Px.Abs(this, 712f);
    pheader(a, "الرسائل");
    pcard(a, 17.3f, 109.9f, 325.3f, 142.7f, 14.7f, 0xBDFFFFFF, 0xF2E9E1FA);

    final EditText in = pfield(a, 31.7f, 132.3f, 296.7f, 34f, "اكتب إشعار…", 0, null);

    String[] quick = {"وحشتيني", "فاكرة؟", "قلبي"};
    float[] cw = {60.4f, 48.9f, 40f};
    float cx = 267.9f;
    for (int i = 0; i < 3; i++) {
      final String q = quick[i];
      pcard(a, cx, 173.6f, cw[i], 22f, 5.3f, 0xF2F4EFFF, 0);
      a.put(Px.text(this, q, 9.7f, 0xFF5A3CD8, Px.alex(this, 600), Gravity.CENTER), cx, 173.6f, cw[i], 22f);
      View hit = new View(this);
      hit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sendNotif(q); } });
      a.put(hit, cx, 173.6f, cw[i], 22f);
      cx = cx - cw[i] - 4.7f;
    }

    View send = new View(this);
    send.setBackground(new Px.CardBg(0xF2EFE9FF, 0xFFE3D8FB, 18.65f, 0f, 0f, 0f, 0f));
    send.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        String txt = in.getText().toString().trim();
        if (txt.length() == 0) return;
        in.setText("");
        sendNotif(txt);
      }
    });
    a.put(send, 31.7f, 202.9f, 37.3f, 37.3f);
    a.put(U.icon(this, R.drawable.px_ic_send, 0xFF3F22B8, 16f), 42.35f, 213.55f, 16f, 16f);

    a.put(Px.text(this, "اتبعت", 9.7f, 0xFF8C86A7, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 263.9f, 322.7f, 11.3f);
    List<Store.Note> notes = Store.get(this).notes();
    for (int i = 0; i < 4 && i < notes.size(); i++) {
      Store.Note n = notes.get(i);
      float y = 280.6f + i * 51f;
      a.put(Px.text(this, n.body, 11.7f, 0xFF161132, Px.alex(this, 600), Gravity.RIGHT), 200f, y + 11.4f, 141.4f, 13.3f);
      a.put(Px.text(this, J.clock(n.ts) + " · اتبعتت", 9.7f, 0xFF827C9D, Px.alex(this, 400), Gravity.RIGHT), 200f, y + 28f, 141.4f, 11.3f);
      ppill(a, 18.7f, y + 11.4f, 39.4f, "اتبعت", 0xF2F4EFFF, 0xFF5A3CD8);
    }
    return pscroll(a);
  }

  private void sendNotif(String text) {
    try {
      JSONObject p = new JSONObject();
      p.put("text", text);
      Net.publish("notif", p);
      Store.Note n = new Store.Note();
      n.id = "n-" + System.currentTimeMillis();
      n.body = text;
      n.ts = J.now();
      Store.get(this).addNote(n);
      Toast.makeText(this, "اتبعت ♥", Toast.LENGTH_SHORT).show();
      show(1);
    } catch (Throwable t) { }
  }

  // ---------- memories ----------
  private View memPage() {
    Px.Abs a = new Px.Abs(this, 712f);
    pheader(a, "الصور");

    View up = new View(this);
    up.setBackground(new Px.DashBg(0x99F8F4FF, 0xFFCFC0F7, 12.7f));
    up.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pickPhoto(REQ_MEM_PHOTO); } });
    a.put(up, 17.3f, 109.9f, 325.3f, 93.3f);
    a.put(U.icon(this, R.drawable.px_ic_plus, 0xFF5A3CD7, 16f), 172f, 137.3f, 16f, 16f);
    a.put(Px.text(this, pendingMem.length() > 0 ? "الصورة جاهزة — اكتب حكايتها" : "ضيف صورة للذكريات", 10.3f, 0xFF5A3CD7, Px.alex(this, 600), Gravity.CENTER), 27.3f, 158f, 305.3f, 14f);

    a.put(Px.text(this, "آخر الصور", 9.7f, 0xFF8C86A7, Px.alex(this, 600), Gravity.RIGHT), 18.7f, 214.6f, 322.7f, 11.3f);

    List<Store.Mem> mems = Store.get(this).mems();
    float[] gx = {237.8f, 127.6f, 17.3f};
    for (int i = 0; i < mems.size() && i < 9; i++) {
      float x = gx[i % 3], y = 236.6f + (i / 3) * 105.3f;
      View tile = new View(this);
      tile.setBackground(new Px.CardBg(0x66F8F4FF, 0xFFE9E1FA, 9.3f, 0f, 0f, 0f, 0f));
      a.put(tile, x, y, 104.9f, 100f);
      if (true) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (mems.get(i).path != null && mems.get(i).path.length() > 0) iv.setImageURI(Uri.fromFile(new File(mems.get(i).path)));
        a.put(iv, x, y, 104.9f, 100f);
      }
    }
    return pscroll(a);
  }

  // ---------- settings ----------
  private View settingsPage() {
    LinearLayout c = pageCol();
    c.addView(U.heading(this, "الإعدادات", 24f, U.INK), mp());
    LinearLayout card = card(U.CARD, 22);
    card.setPadding(0, dp(4), 0, dp(4));

    card.addView(row(R.drawable.ic_heart, "بداية العلاقة", J.shortDate(Core.start()) + " " + J.parse(Core.start()).get(Calendar.YEAR), new Runnable() {
      public void run() { pickDate(true); }
    }));
    card.addView(divider());
    card.addView(row(R.drawable.ic_gift, "عيد ميلادها", J.shortDate(Core.bday()), new Runnable() {
      public void run() { pickDate(false); }
    }));
    card.addView(divider());
    card.addView(row(R.drawable.ic_clock, "وقت فتح الصندوق", J.time12(Core.open()), new Runnable() {
      public void run() { pickTime(); }
    }));
    card.addView(divider());
    card.addView(row(R.drawable.ic_spark, "الخط", U.fontOk(this) ? "عثماني ✓" : "خط النظام", null));
    card.addView(divider());
    card.addView(row(R.drawable.ic_lock, "كود لوحة التحكم", "اضغط للتغيير", new Runnable() {
      public void run() { changeCode(); }
    }));
    c.addView(card, mpGap(14));

    TextView push = U.softButton(this, "ابعت الإعدادات لتوتو", new Runnable() {
      public void run() { Sync.publishSettings(); Toast.makeText(Admin.this, "اتبعتت", Toast.LENGTH_SHORT).show(); }
    });
    c.addView(push, mpGap(14));

    LinearLayout info = card(U.CARD, 22);
    info.addView(t("الاتصال", 12f, U.MUTED, 500), mp());
    info.addView(t(Sync.running ? "شغال — بيوصل الإشعارات" : "بيتصل...", 13.5f, U.INK, 600), mpGap(3));
    info.addView(t("الإصدار " + U.appVer(this), 11.5f, U.MUTED, 500), mpGap(8));
    c.addView(info, mpGap(12));
    TextView upd = U.button(this, "تحقق من التحديث", U.SOFT, U.DEEP, new Runnable() {
      public void run() { checkUpdate(); }
    });
    c.addView(upd, mpGap(12));
    return scroll(c);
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

  private View row(int icon, String title, String value, final Runnable onClick) {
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
      r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
    }
    return r;
  }

  private void pickDate(final boolean start) {
    Calendar cal = J.parse(start ? Core.start() : Core.bday());
    DatePickerDialog d = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
      public void onDateSet(DatePicker view, int y, int m, int day) {
        String v = y + "-" + (m + 1 < 10 ? "0" : "") + (m + 1) + "-" + (day < 10 ? "0" : "") + day;
        Core.set(start ? "start" : "bday", v);
        Sync.publishSettings();
        show(3);
      }
    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
    d.show();
  }

  private void pickTime() {
    Calendar cal = J.parseTime(Core.open());
    TimePickerDialog d = new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
      public void onTimeSet(TimePicker view, int h, int m) {
        String v = (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
        Core.set("open", v);
        Sync.publishSettings();
        Alarms.schedule(Admin.this);
        show(tab);
      }
    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true);
    d.show();
  }

  private void changeCode() {
    final EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("كود جديد");
    new AlertDialog.Builder(this).setTitle("كود جديد").setView(e).setPositiveButton("حفظ", new android.content.DialogInterface.OnClickListener() {
      public void onClick(android.content.DialogInterface d, int w) {
        String v = e.getText().toString().trim();
        if (v.length() >= 4) {
          Core.set("code", v);
          Toast.makeText(Admin.this, "الكود اتغيّر", Toast.LENGTH_SHORT).show();
        }
      }
    }).setNegativeButton("إلغاء", null).show();
  }

  // ---------- media ----------
  private void pickPhoto(int req) {
    try {
      Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("image/*");
      startActivityForResult(i, req);
    } catch (Throwable t) {
      Toast.makeText(this, "مش قادر أفتح المعرض", Toast.LENGTH_SHORT).show();
    }
  }

  protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (res != RESULT_OK || data == null || data.getData() == null) return;
    try {
      File dir = new File(getFilesDir(), "upload");
      if (!dir.exists()) dir.mkdirs();
      File f = new File(dir, "img-" + System.currentTimeMillis() + ".jpg");
      InputStream in = getContentResolver().openInputStream(data.getData());
      FileOutputStream o = new FileOutputStream(f);
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      in.close();
      o.close();
      if (req == REQ_BOX_PHOTO) pendingMedia = f.getAbsolutePath();
      else pendingMem = f.getAbsolutePath();
      show(tab);
    } catch (Throwable t) {
      Toast.makeText(this, "مش قادر أقرا الصورة", Toast.LENGTH_SHORT).show();
    }
  }

  private void toggleRec() {
    try {
      if (!recording) {
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
          requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 13);
          return;
        }
        File dir = new File(getFilesDir(), "upload");
        if (!dir.exists()) dir.mkdirs();
        recFile = new File(dir, "voice-" + System.currentTimeMillis() + ".m4a");
        rec = new MediaRecorder();
        rec.setAudioSource(MediaRecorder.AudioSource.MIC);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        rec.setOutputFile(recFile.getAbsolutePath());
        rec.prepare();
        rec.start();
        recording = true;
      } else {
        rec.stop();
        rec.release();
        rec = null;
        recording = false;
        pendingMedia = recFile.getAbsolutePath();
      }
      show(0);
    } catch (Throwable t) {
      recording = false;
      Toast.makeText(this, "التسجيل مش شغال", Toast.LENGTH_SHORT).show();
    }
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
          Toast.makeText(Admin.this, "إنت على آخر إصدار", Toast.LENGTH_SHORT).show();
          return;
        }
        new AlertDialog.Builder(Admin.this)
            .setTitle("تحديث جديد")
            .setMessage("الإصدار " + ver + " جاهز. تحمّله وتثبّته؟")
            .setPositiveButton("تحميل", new android.content.DialogInterface.OnClickListener() {
              public void onClick(android.content.DialogInterface d, int w) { Update.open(Admin.this, url); }
            })
            .setNegativeButton("بعدين", null)
            .show();
    }
  }
}
