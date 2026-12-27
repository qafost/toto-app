package com.toto.admin;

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
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

/** مدير الروايات: إضافة وتعديل ونشر، وصندوق طلبات «روايات جديدة». */
public class Admin extends Activity {
  private FrameLayout root;
  private int dp(float v) { return Kit.dp(this, v); }

  protected void onCreate(Bundle b) {
    setTheme(R.style.AppTheme);
    super.onCreate(b);
    Core.init(getApplicationContext(), true);
    try {
      Notif.channels(this);
      root = new FrameLayout(this);
      root.setBackground(Kit.bgGrad(this));
      root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      setContentView(root);
      if (!Secret.ready()) pair(); else list();
      if (b == null) SplashPortal.attach(this);
    } catch (Throwable t) { setContentView(U.crashView(this, t)); }
  }

  private void pair() {
    root.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setBackground(Kit.bgGrad(this));
    col.setPadding(dp(28), dp(90), dp(28), dp(40));
    col.addView(Kit.markTile(this, 56));
    col.addView(Kit.space(this, 22));
    col.addView(Kit.text(this, "كود الأدمن", 30, Kit.INK, 700));
    col.addView(Kit.space(this, 20));
    final EditText in = new EditText(this);
    in.setHint("••••••••");
    in.setTextSize(18);
    in.setTextColor(Kit.INK);
    in.setGravity(Gravity.CENTER);
    in.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    in.setBackground(Kit.bg(Kit.TINT, 24, this));
    col.addView(in, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
    col.addView(Kit.space(this, 16));
    col.addView(Kit.primaryButton(this, "يلا", new View.OnClickListener() {
      public void onClick(View v) {
        String c = Secret.normalize(in.getText().toString());
        if (c.length() < 6) return;
        Secret.save(c);
        list();
      }
    }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    root.addView(col);
  }

  private void list() {
    root.removeAllViews();
    final ScrollView sc = new ScrollView(this);
    final LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(52), dp(24), dp(40));
    sc.addView(col);
    root.addView(sc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    LinearLayout head = Kit.row(this);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(Kit.text(this, "الروايات", 30, Kit.INK, 700), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    TextView add = Kit.primaryButton(this, "+ رواية", new View.OnClickListener() {
      public void onClick(View v) { edit(null); }
    });
    head.addView(add, new LinearLayout.LayoutParams(dp(110), dp(44)));
    col.addView(head);
    col.addView(Kit.space(this, 18));

    List<Novels.Novel> all = Novels.all(this, false);
    if (all.isEmpty()) col.addView(Kit.text(this, "مفيش روايات لسه — اضغط «+ رواية».", 14, Kit.INK60, 400));
    for (final Novels.Novel n : all) {
      LinearLayout row = Kit.row(this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setBackground(Kit.bg(0xF2FFFFFF, 18, 0x1A5B3FE0, 1, this));
      row.setPadding(dp(14), dp(12), dp(14), dp(12));
      LinearLayout info = Kit.col(this);
      info.addView(Kit.text(this, n.title, 16, Kit.INK, 600));
      info.addView(Kit.text(this, n.pages.size() + " صفحة · " + (n.published ? "منشورة" : "مخفية"), 12, Kit.INK60, 400));
      row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      TextView pub = Kit.text(this, n.published ? "إخفاء" : "نشر", 13, 0xFF7C5CFF, 600);
      pub.setPadding(dp(10), dp(8), dp(10), dp(8));
      pub.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { n.published = !n.published; Novels.save(Admin.this, n); push(n); list(); }
      });
      row.addView(pub);
      row.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { edit(n); }
      });
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      rp.bottomMargin = dp(12);
      col.addView(row, rp);
    }

    col.addView(Kit.space(this, 20));
    col.addView(Kit.text(this, "طلبات «روايات جديدة»", 18, Kit.INK, 700));
    col.addView(Kit.space(this, 10));
    final LinearLayout inbox = Kit.col(this);
    col.addView(inbox);
    inbox.addView(Kit.text(this, "بنجيب الطلبات…", 13, Kit.INK60, 400));
    new Thread(new Runnable() {
      public void run() {
        final StringBuilder sb = new StringBuilder();
        try {
          String s = Net.fetch(Cfg.WORKER + "/requests");
          JSONArray a = new JSONArray(s == null ? "[]" : s);
          for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            sb.append("• ").append(o.optString("novel")).append("  —  ").append(ago(o.optLong("at", 0))).append("\n");
          }
        } catch (Throwable t) { }
        runOnUiThread(new Runnable() {
          public void run() {
            inbox.removeAllViews();
            inbox.addView(Kit.text(Admin.this, sb.length() == 0 ? "مفيش طلبات جديدة." : sb.toString().trim(), 13, Kit.INK60, 400));
          }
        });
      }
    }).start();
  }

  private static String ago(long t) {
    long m = Math.max(0, (System.currentTimeMillis() - t) / 60000L);
    if (m < 60) return "من " + m + " دقيقة";
    long h = m / 60;
    if (h < 24) return "من " + h + " ساعة";
    return "من " + (h / 24) + " يوم";
  }

  /** المحرر: بيانات الرواية + الصفحات. كل سطر فاضي = صفحة جديدة، [chapter:…] و[img:…|caption]. */
  private void edit(Novels.Novel n) {
    root.removeAllViews();
    final Novels.Novel novel = n != null ? n : new Novels.Novel();
    ScrollView sc = new ScrollView(this);
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(52), dp(24), dp(40));
    sc.addView(col);
    root.addView(sc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    col.addView(Kit.text(this, n == null ? "رواية جديدة" : "تعديل الرواية", 26, Kit.INK, 700));
    col.addView(Kit.space(this, 16));
    final EditText title = field(col, "العنوان", novel.title);
    final EditText author = field(col, "الكاتب", novel.author);
    final EditText cover = field(col, "مسار صورة الغلاف", novel.cover);
    final EditText body = field(col, "الصفحات", flatten(novel));
    body.setMinLines(12);
    body.setGravity(Gravity.TOP | Gravity.RIGHT);
    body.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    body.setTypeface(Novels.naskh(this));
    col.addView(Kit.text(this, "سطر فاضي = صفحة جديدة · [chapter:اسم الفصل] · [img:مسار|تعليق]", 11, Kit.INK40, 400));
    col.addView(Kit.space(this, 16));

    col.addView(Kit.primaryButton(this, "حفظ ونشر", new View.OnClickListener() {
      public void onClick(View v) {
        novel.title = title.getText().toString().trim();
        novel.author = author.getText().toString().trim();
        novel.cover = cover.getText().toString().trim();
        if (novel.id.length() == 0) novel.id = "n" + System.currentTimeMillis();
        novel.pages = parse(body.getText().toString());
        novel.published = true;
        Novels.save(Admin.this, novel);
        push(novel);
        list();
      }
    }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
    col.addView(Kit.space(this, 10));
    col.addView(Kit.primaryButton(this, "رجوع", new View.OnClickListener() {
      public void onClick(View v) { list(); }
    }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
  }

  private EditText field(LinearLayout col, String hint, String value) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setText(value == null ? "" : value);
    e.setTextSize(15);
    e.setTextColor(Kit.INK);
    e.setHintTextColor(Kit.INK40);
    e.setBackground(Kit.bg(0xF2FFFFFF, 16, 0x1A5B3FE0, 1, this));
    e.setPadding(dp(14), dp(12), dp(14), dp(12));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.bottomMargin = dp(12);
    col.addView(e, lp);
    return e;
  }

  private static String flatten(Novels.Novel n) {
    StringBuilder sb = new StringBuilder();
    String last = null;
    for (Novels.Page p : n.pages) {
      if (p.chapter != null && p.chapter.length() > 0 && !p.chapter.equals(last)) {
        sb.append("[chapter:").append(p.chapter).append("]\n\n");
        last = p.chapter;
      }
      if ("image".equals(p.kind)) sb.append("[img:").append(p.image).append("|").append(p.caption).append("]\n\n");
      else sb.append(p.body).append("\n\n");
    }
    return sb.toString().trim();
  }

  private static List<Novels.Page> parse(String s) {
    List<Novels.Page> out = new java.util.ArrayList<Novels.Page>();
    String chapter = "";
    for (String block : s.split("\n\\s*\n")) {
      String b = block.trim();
      if (b.length() == 0) continue;
      if (b.startsWith("[chapter:") && b.endsWith("]")) { chapter = b.substring(9, b.length() - 1).trim(); continue; }
      Novels.Page p = new Novels.Page();
      p.chapter = chapter;
      if (b.startsWith("[img:") && b.endsWith("]")) {
        String in = b.substring(5, b.length() - 1);
        int bar = in.indexOf('|');
        p.kind = "image";
        p.image = bar >= 0 ? in.substring(0, bar).trim() : in.trim();
        p.caption = bar >= 0 ? in.substring(bar + 1).trim() : "";
      } else {
        p.kind = "text";
        p.body = b;
      }
      out.add(p);
    }
    return out;
  }

  private void push(final Novels.Novel n) {
    new Thread(new Runnable() {
      public void run() {
        try {
          JSONObject o = new JSONObject();
          o.put("id", n.id); o.put("title", n.title); o.put("author", n.author);
          o.put("cover", n.cover); o.put("published", n.published); o.put("ts", n.ts);
          JSONArray ps = new JSONArray();
          for (Novels.Page p : n.pages) {
            JSONObject j = new JSONObject();
            j.put("kind", p.kind); j.put("body", p.body); j.put("image", p.image);
            j.put("caption", p.caption); j.put("chapter", p.chapter);
            ps.put(j);
          }
          o.put("pages", ps);
          Net.postJson(Cfg.WORKER + "/novel", o.toString());
        } catch (Throwable t) { }
      }
    }).start();
  }
}
