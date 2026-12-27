package com.toto.admin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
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
import android.widget.TextView;
import com.toto.core.*;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** تطبيق الإدارة: بينزّل الستوري ويبعت الرسايل. نفس الكيت بالظبط. */
public class Admin extends Activity {
  private FrameLayout root, content;
  private LinearLayout bar;
  private TextView[] labels = new TextView[4];
  private Kit.Icon[] icons = new Kit.Icon[4];
  private int tab = 0;
  private EditText word, song, artist, msg;
  private ImageView preview;
  private File picked;
  private String pickedKind = "image";
  private String pickedFor = "story";
  private File memFile;
  private File songFile;
  private ImageView memPreview;
  private EditText memCaption;
  private TextView status;

  private static final String[] TABS = {"ستوري", "صندوق", "رسالة", "أنا"};
  private static final String[] ICONS = {Kit.P_PLAY, Kit.P_GIFT, Kit.P_MSG, Kit.P_USER};

  private int dp(float v) { return Kit.dp(this, v); }

  protected void onCreate(Bundle b) {
    setTheme(R.style.AppTheme);
    super.onCreate(b);
    Core.init(getApplicationContext(), false);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    try {
      Notif.channels(this);
      root = new FrameLayout(this);
      root.setBackground(Kit.bgGrad(this));
      root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      setContentView(root);
      if (!Secret.ready()) pair(); else main();
      if (b == null) SplashPortal.attach(this);
    } catch (Throwable t) {
      setContentView(U.crashView(this, t));
    }
  }

  private void pair() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(28), dp(90), dp(28), dp(40));
    col.addView(Kit.markTile(this, 64));
    col.addView(Kit.space(this, 26));
    col.addView(Kit.text(this, "كود التوتو", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 10));
    col.addView(Kit.text(this, "نفس الكود اللي في تطبيقها. بيتكتب مرة واحدة.", 15, Kit.INK60, 400));
    col.addView(Kit.space(this, 26));
    final EditText in = new EditText(this);
    in.setHint("••••••••");
    in.setTextSize(18);
    in.setTextColor(Kit.INK);
    in.setHintTextColor(Kit.INK40);
    in.setGravity(Gravity.CENTER);
    in.setTypeface(Kit.font(this, 600));
    in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
    in.setBackground(Kit.bg(Kit.TINT, 24, this));
    in.setPadding(dp(18), dp(14), dp(18), dp(14));
    in.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(in, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));
    col.addView(Kit.space(this, 16));
    TextView go = Kit.primaryButton(this, "يلا", new View.OnClickListener() {
      public void onClick(View v) {
        String c = Secret.normalize(in.getText().toString());
        if (c.length() < 6) { return; }
        Secret.save(c);
        root.removeAllViews();
        main();
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    root.addView(col);
  }

  private void main() {
    root.removeAllViews();
    content = new FrameLayout(this);
    root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    FrameLayout holder = new FrameLayout(this);
    FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68));
    hp.gravity = Gravity.BOTTOM;
    hp.setMargins(dp(20), 0, dp(20), dp(24));
    bar = Kit.row(this);
    bar.setGravity(Gravity.CENTER);
    bar.setBackground(Kit.bg(0xF2FFFFFF, 34, this));
    bar.setElevation(dp(14));
    for (int i = 0; i < 4; i++) {
      final int idx = i;
      LinearLayout item = Kit.col(this);
      item.setGravity(Gravity.CENTER);
      icons[i] = new Kit.Icon(this, ICONS[i], 22, Kit.INACTIVE, false);
      labels[i] = Kit.text(this, TABS[i], 10, Kit.INACTIVE, 600, Gravity.CENTER);
      labels[i].setGravity(Gravity.CENTER);
      LinearLayout ic = Kit.row(this);
      ic.setGravity(Gravity.CENTER);
      ic.addView(icons[i]);
      item.addView(ic);
      item.addView(labels[i]);
      item.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { show(idx); }
      });
      bar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }
    holder.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.addView(holder, hp);
    show(0);
  }

  private void show(int t) {
    tab = t;
    for (int i = 0; i < 4; i++) {
      labels[i].setTextColor(i == t ? Kit.DEEP : Kit.INACTIVE);
      icons[i].tint(i == t ? Kit.DEEP : Kit.INACTIVE);
    }
    content.removeAllViews();
    try {
      View v;
      if (t == 0) v = storyComposer();
      else if (t == 1) v = boxScreen();
      else if (t == 2) v = messageScreen();
      else v = meScreen();
      ScrollView sv = new ScrollView(this);
      sv.setFillViewport(true);
      sv.addView(v);
      content.addView(sv);
    } catch (Throwable e) {
      content.addView(U.crashView(this, e));
    }
  }

  private EditText field(String hint, int lines) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setTextSize(16);
    e.setTextColor(Kit.INK);
    e.setHintTextColor(Kit.INK40);
    e.setTypeface(Kit.font(this, 400));
    e.setBackground(Kit.bg(Kit.TINT, 18, this));
    e.setPadding(dp(16), dp(14), dp(16), dp(14));
    e.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    if (lines > 1) { e.setMinLines(lines); e.setGravity(Gravity.TOP | Gravity.RIGHT); }
    return e;
  }

  private View storyComposer() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "ستوري جديدة", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 16));

    FrameLayout pick = new FrameLayout(this);
    pick.setBackground(Kit.bg(Kit.L100, 24, this));
    preview = new ImageView(this);
    preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
    preview.setAlpha(0.9f);
    pick.addView(preview, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    View icon = new Kit.Icon(this, Kit.P_IMAGE, 30, Kit.DEEP);
    FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(30), dp(30));
    ilp.gravity = Gravity.CENTER;
    pick.addView(icon, ilp);
    pick.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { choose("image/*", "image"); }
    });
    col.addView(pick, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
    col.addView(Kit.space(this, 14));

    word = field("الكلمة اللي معاها", 1);
    col.addView(word, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 10));
    song = field("اسم الأغنية", 1);
    col.addView(song, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 10));
    artist = field("المطرب", 1);
    col.addView(artist, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 10));
    TextView songPick = Kit.tonalButton(this, "اختار ملف الأغنية", new View.OnClickListener() {
      public void onClick(View v) {
        pickedFor = "song";
        choose("audio/*", "audio");
      }
    });
    col.addView(songPick, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    col.addView(Kit.space(this, 18));

    status = Kit.text(this, "", 13, Kit.INK60, 400);
    col.addView(status);
    col.addView(Kit.space(this, 8));

    TextView go = Kit.primaryButton(this, "انشر الستوري", new View.OnClickListener() {
      public void onClick(View v) { publishStory(); }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    return col;
  }

  private void choose(String type, String kind) {
    try {
      pickedKind = kind;
      pickedFor = "story";
      Intent i = new Intent(Intent.ACTION_GET_CONTENT);
      i.setType(type);
      startActivityForResult(Intent.createChooser(i, "اختار"), 31);
    } catch (Throwable t) { toast("مش لاقي ملفات"); }
  }

  protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    try {
      if (req == 31 && res == RESULT_OK && data != null && data.getData() != null) {
        Uri u = data.getData();
        String name = "story-" + System.currentTimeMillis() + ("video".equals(pickedKind) ? ".mp4" : ".jpg");
        File f = new File(getCacheDir(), name);
        InputStream in = getContentResolver().openInputStream(u);
        FileOutputStream out = new FileOutputStream(f);
        byte[] buf = new byte[32768];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close(); out.close();
        if ("song".equals(pickedFor)) {
          songFile = f;
          if (status != null) status.setText("الأغنية جاهزة");
          return;
        }
        if ("mem".equals(pickedFor)) {
          memFile = f;
          if (memPreview != null) {
            Bitmap bm2 = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bm2 != null) memPreview.setImageBitmap(bm2);
          }
          if (status != null) status.setText("الذكرى جاهزة");
          return;
        }
        picked = f;
        if ("image".equals(pickedKind)) {
          Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath());
          if (bm != null) preview.setImageBitmap(bm);
        } else {
          preview.setImageResource(0);
        }
        if (status != null) status.setText("الملف اتظبط");
      }
    } catch (Throwable t) { toast("مش عارف أقرا الملف"); }
  }

  private void publishStory() {
    final String w = word == null ? "" : word.getText().toString().trim();
    final String s = song == null ? "" : song.getText().toString().trim();
    final String a = artist == null ? "" : artist.getText().toString().trim();
    if (picked == null) { toast("اختار صورة أو فيديو الأول"); return; }
    if (status != null) status.setText("بترفع…");
    new Thread(new Runnable() {
      public void run() {
        String url = Ai.upload(picked, pickedKind);
        String songUrl = (songFile != null) ? Ai.upload(songFile, "audio") : null;
        boolean okk = false;
        if (url != null) {
          try {
            JSONObject p = new JSONObject();
            p.put("word", w);
            p.put("song", s);
            p.put("artist", a);
            p.put("media", url);
            p.put("kind", pickedKind);
            if (songUrl != null) p.put("songUrl", songUrl);
            Net.publish("story", p);
            okk = true;
          } catch (Throwable t) { okk = false; }
        }
        final boolean ok = okk;
        Core.ui(new Runnable() {
          public void run() {
            if (status != null) status.setText(ok ? "اتنشرت، ووصلها إشعار ♥" : "الرفع مش ناجح، جرّب تاني");
            if (ok) toast("اتنشرت");
          }
        });
      }
    }).start();
  }

  private EditText boxText;

  private View boxScreen() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "صندوق النهاردة", 34, Kit.INK, 700));
    col.addView(Kit.text(this, "بتفتحه مرة واحدة الصبح.", 13, Kit.INK60, 400));
    col.addView(Kit.space(this, 18));
    boxText = field("اكتب اللي جوا الصندوق…", 5);
    col.addView(boxText, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)));
    col.addView(Kit.space(this, 18));
    TextView go = Kit.primaryButton(this, "حطه", new View.OnClickListener() {
      public void onClick(View v) {
        String t = boxText == null ? "" : boxText.getText().toString().trim();
        if (t.length() == 0) return;
        try {
          JSONObject p = new JSONObject();
          p.put("date", J.today());
          p.put("kind", "text");
          p.put("body", t);
          p.put("openAt", Core.open());
          Net.publish("box", p);
          boxText.setText("");
          toast("اتحط، وهتوصلها الصبح");
        } catch (Throwable e) { toast("مش نافع"); }
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    return col;
  }

  private View messageScreen() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "رسالة", 34, Kit.INK, 700));
    col.addView(Kit.text(this, "بتوصلها كإشعار على طول.", 13, Kit.INK60, 400));
    col.addView(Kit.space(this, 18));
    msg = field("اكتب رسالتك…", 4);
    col.addView(msg, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(140)));
    col.addView(Kit.space(this, 18));
    TextView go = Kit.primaryButton(this, "ابعت", new View.OnClickListener() {
      public void onClick(View v) {
        String t = msg == null ? "" : msg.getText().toString().trim();
        if (t.length() == 0) return;
        try {
          JSONObject p = new JSONObject();
          p.put("text", t);
          Net.publish("notif", p);
          msg.setText("");
          toast("اتبعتت");
        } catch (Throwable e) { toast("مش نافع"); }
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    return col;
  }

  private View meScreen() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "أنا", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 16));
    LinearLayout card = Kit.col(this);
    card.setBackground(Kit.bg(Kit.TINT, 28, this));
    card.setPadding(dp(18), dp(18), dp(18), dp(18));
    card.addView(Kit.text(this, "محمد", 22, Kit.INK, 600));
    final TextView codeLine = Kit.text(this, "الكود: " + Secret.masked(), 13, Kit.INK60, 400);
    final boolean[] codeShown = {false};
    codeLine.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        if (codeShown[0]) { codeLine.setText("الكود: " + Secret.masked()); codeShown[0] = false; return; }
        codeLine.setText("الكود: " + Secret.code());
        codeShown[0] = true;
      }
    });
    card.addView(codeLine);
    TextView rotate = Kit.tonalButton(this, "غيّر الكود", new View.OnClickListener() {
      public void onClick(View v) {
        String c = Secret.fresh();
        Secret.save(c);
        codeLine.setText("الكود: " + c);
        codeShown[0] = true;
        toast("الكود الجديد: " + c + " — اكتبه في تطبيقها");
      }
    });
    col.addView(card);
    col.addView(Kit.space(this, 10));
    col.addView(rotate);
    col.addView(Kit.space(this, 18));
    String seen = Core.get("story_seen_by_her", "");
    col.addView(Kit.text(this, seen.length() > 0 ? "آخر ستوري: شافتها ♥" : "آخر ستوري: لسه", 14, Kit.INK60, 400));
    col.addView(Kit.space(this, 18));
    col.addView(Kit.space(this, 24));
    col.addView(Kit.text(this, "التواريخ", 17, Kit.INK, 600));
    col.addView(Kit.space(this, 10));
    final EditText st = field("بداية الحكاية 2021-08-16", 1);
    st.setText(Core.start());
    st.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(st, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 8));
    final EditText bd = field("عيد ميلادها 2009-09-09", 1);
    bd.setText(Core.bday());
    bd.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(bd, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 8));
    final EditText op = field("ميعاد فتح الصندوق 07:00", 1);
    op.setText(Core.open());
    op.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(op, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 10));
    TextView saveDates = Kit.primaryButton(this, "حفظ التواريخ", new View.OnClickListener() {
      public void onClick(View v) {
        String a = st.getText().toString().trim();
        String b = bd.getText().toString().trim();
        String c = op.getText().toString().trim();
        if (!a.matches("\\d{4}-\\d{2}-\\d{2}") || !b.matches("\\d{4}-\\d{2}-\\d{2}") || !c.matches("\\d{1,2}:\\d{2}")) {
          toast("التواريخ بالشكل 2026-08-16 والوقت 07:00");
          return;
        }
        try {
          JSONObject p = new JSONObject();
          p.put("start", a);
          p.put("bday", b);
          p.put("open", c);
          Net.publish("settings", p);
          Core.set("start", a);
          Core.set("bday", b);
          Core.set("open", c);
          toast("اتحفظت");
        } catch (Throwable e) { toast("مش نافع"); }
      }
    });
    col.addView(saveDates, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    col.addView(Kit.space(this, 24));
    col.addView(Kit.text(this, "ذكرى جديدة", 17, Kit.INK, 600));
    col.addView(Kit.space(this, 10));
    memPreview = new ImageView(this);
    memPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
    memPreview.setBackground(Kit.bg(Kit.L100, 20, this));
    memPreview.setMinimumHeight(dp(150));
    memPreview.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        pickedFor = "mem";
        choose("image/*", "image");
      }
    });
    col.addView(memPreview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));
    col.addView(Kit.space(this, 8));
    memCaption = field("كابشن الذكرى", 1);
    col.addView(memCaption, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 8));
    TextView addMem = Kit.primaryButton(this, "ضيف الذكرى", new View.OnClickListener() {
      public void onClick(View v) {
        if (memFile == null) { toast("اختار صورة الأول"); return; }
        final String cap = memCaption.getText().toString().trim();
        toast("بترفع…");
        new Thread(new Runnable() {
          public void run() {
            final String url = Ai.upload(memFile, "image");
            boolean ok = false;
            if (url != null) {
              try {
                JSONObject p = new JSONObject();
                p.put("media", url);
                p.put("caption", cap);
                p.put("date", J.today());
                Net.publish("memory", p);
                ok = true;
              } catch (Throwable t) { }
            }
            final boolean done = ok;
            Core.ui(new Runnable() {
              public void run() {
                if (done) { toast("اتضافت"); memFile = null; memPreview.setImageResource(0); memCaption.setText(""); }
                else toast("الرفع مش ناجح — الـWorker لسه مش منشور");
              }
            });
          }
        }).start();
      }
    });
    col.addView(addMem, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    col.addView(Kit.space(this, 24));
    col.addView(Kit.text(this, "مناسبة جديدة", 17, Kit.INK, 600));
    col.addView(Kit.space(this, 10));
    final EditText occTitle = field("اسم المناسبة", 1);
    col.addView(occTitle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 8));
    final EditText occDate = field("التاريخ 2027-02-14", 1);
    occDate.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    col.addView(occDate, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 10));
    TextView addOcc = Kit.primaryButton(this, "ضيفها", new View.OnClickListener() {
      public void onClick(View v) {
        String t = occTitle.getText().toString().trim();
        String d = occDate.getText().toString().trim();
        if (t.length() == 0 || !d.matches("\\d{4}-\\d{2}-\\d{2}")) { toast("اكتب الاسم والتاريخ بالشكل 2027-02-14"); return; }
        try {
          JSONObject p = new JSONObject();
          p.put("title", t);
          p.put("date", d);
          Net.publish("occasion", p);
          occTitle.setText("");
          occDate.setText("");
          toast("اتضافت");
        } catch (Throwable e) { toast("مش نافع"); }
      }
    });
    col.addView(addOcc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
    col.addView(Kit.space(this, 24));
    TextView up = Kit.tonalButton(this, "التحديث", new View.OnClickListener() {
      public void onClick(View v) {
        Update.check(Admin.this, new Update.Cb() {
          public void done(boolean newer, int version, String url) {
            if (newer && url.length() > 0) Update.open(Admin.this, url);
            else toast("آخر إصدار");
          }
        });
      }
    });
    col.addView(up);
    return col;
  }

  private void toast(String s) {
    try { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
  }
}
