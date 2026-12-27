package com.toto.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognizerIntent;
import android.speech.RecognitionListener;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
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
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class Home extends Activity {
  private FrameLayout root, content;
  private LinearLayout bar;
  private TextView[] labels = new TextView[4];
  private Kit.Icon[] icons = new Kit.Icon[4];
  private int tab = 0;
  private Kit.Presence presence;
  private JSONArray chat = new JSONArray();
  private SpeechRecognizer sr;
  private TextToSpeech tts;
  private boolean listening = false;
  private EditText composer;
  private FrameLayout voiceLayer;
  private android.media.MediaPlayer songPlayer;
  private String songPlaying = "";

  private static final String[] STARTERS = {"نظّمي يومي", "فكّريني بحاجة", "إيه رأيك في…", "رتّبي مواعيدي"};
  private static final String[] STARTER_ICONS = {Kit.P_CAL, Kit.P_BELL, Kit.P_MSG, Kit.P_CLOCK};
  private static final String[] TAB_NAMES = {"المساعد", "الستوري", "المحادثات", "أنا"};
  private static final String[] TAB_ICONS = {Kit.P_HEARTLINE, Kit.P_PLAY, Kit.P_MSG, Kit.P_USER};

  private int dp(float v) { return Kit.dp(this, v); }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    Core.init(getApplicationContext(), true);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    try {
      Notif.channels(this);
      root = new FrameLayout(this);
      root.setBackgroundColor(Kit.SURFACE);
      root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      setContentView(root);
      splashThenGo();
    } catch (Throwable t) {
      setContentView(U.crashView(this, t));
    }
  }

  private void splashThenGo() {
    FrameLayout sp = new FrameLayout(this);
    sp.setBackgroundColor(Kit.SURFACE);
    ImageView iv = new ImageView(this);
    try {
      iv.setImageBitmap(BitmapFactory.decodeStream(getAssets().open("img/splash.png")));
      iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
    } catch (Throwable t) { }
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(160), dp(160));
    lp.gravity = Gravity.CENTER;
    sp.addView(iv, lp);
    root.addView(sp);
    new Handler().postDelayed(new Runnable() {
      public void run() {
        try {
          root.removeAllViews();
          if (!Secret.ready()) showPair(); else showMain();
        } catch (Throwable t) {
          setContentView(U.crashView(Home.this, t));
        }
      }
    }, 650);
  }

  // ---------- pairing ----------
  private void showPair() {
    LinearLayout col = Kit.col(this);
    col.setBackgroundColor(Kit.SURFACE);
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
        Core.set("chat", "[]");
        showMain();
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    root.addView(col);
  }

  // ---------- shell ----------
  private void showMain() {
    root.removeAllViews();
    content = new FrameLayout(this);
    root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    buildBar();
    loadChat();
    show(0);
    try { Sync.setIcon(R.mipmap.ic_launcher); Sync.start(this); } catch (Throwable t) { }
    try { Alarms.schedule(this); } catch (Throwable t) { }
    askPermission();
    try { Notif.channels(this); } catch (Throwable t) { }
  }

  private void buildBar() {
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
      item.setPadding(dp(6), dp(6), dp(6), dp(6));
      icons[i] = new Kit.Icon(this, TAB_ICONS[i], 22, Kit.INACTIVE, i == 0);
      LinearLayout ic = Kit.row(this);
      ic.setGravity(Gravity.CENTER);
      ic.addView(icons[i]);
      labels[i] = Kit.text(this, TAB_NAMES[i], 10, Kit.INACTIVE, 600, Gravity.CENTER);
      labels[i].setGravity(Gravity.CENTER);
      item.addView(ic);
      item.addView(labels[i]);
      item.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { show(idx); }
      });
      bar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }
    holder.addView(bar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.addView(holder, hp);
    paintBar(0);
  }

  private void paintBar(int sel) {
    for (int i = 0; i < 4; i++) {
      boolean on = i == sel;
      labels[i].setTextColor(on ? Kit.DEEP : Kit.INACTIVE);
      icons[i].tint(on ? Kit.DEEP : Kit.INACTIVE);
    }
  }

  private void show(int t) {
    if (t != 1) stopSong();
    tab = t;
    paintBar(t);
    content.removeAllViews();
    try {
      if (t == 0) content.addView(assistant());
      else if (t == 1) content.addView(storyScreen());
      else if (t == 2) content.addView(chatsScreen());
      else {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(meScreen());
        content.addView(sv);
      }
    } catch (Throwable e) {
      content.addView(U.crashView(this, e));
    }
  }

  private String greeting() {
    int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    if (h < 12) return "صباح الخير";
    if (h < 17) return "نهارك سعيد";
    return "مساء الخير";
  }

  private View assistant() {
    FrameLayout f = new FrameLayout(this);
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(170));
    LinearLayout head = Kit.row(this);
    LinearLayout titles = Kit.col(this);
    titles.addView(Kit.text(this, greeting(), 13, Kit.INK40, 600));
    titles.addView(Kit.text(this, "يا توتو", 34, Kit.INK, 700));
    head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    head.addView(Kit.markTile(this, 38));
    col.addView(head);

    FrameLayout ph = new FrameLayout(this);
    presence = new Kit.Presence(this);
    FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(170), dp(170));
    plp.gravity = Gravity.CENTER;
    ph.addView(presence, plp);
    col.addView(ph, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(200)));
    presence.state(Kit.Presence.SILENT);

    TextView t1 = Kit.text(this, "قوليلي أي حاجة", 17, Kit.INK, 600, Gravity.CENTER);
    t1.setGravity(Gravity.CENTER);
    col.addView(t1);
    TextView t2 = Kit.text(this, "أو دوسي المايك واتكلمي", 12, Kit.INK40, 400, Gravity.CENTER);
    t2.setGravity(Gravity.CENTER);
    col.addView(t2);
    col.addView(Kit.space(this, 24));

    for (int r = 0; r < 2; r++) {
      LinearLayout row = Kit.row(this);
      for (int c = 0; c < 2; c++) {
        final int k = r * 2 + c;
        LinearLayout chip = Kit.row(this);
        chip.setBackground(Kit.bg(Kit.TINT, 20, this));
        chip.setPadding(dp(14), 0, dp(14), 0);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.addView(new Kit.Icon(this, STARTER_ICONS[k], 18, Kit.DEEP));
        TextView lab = Kit.text(this, STARTERS[k], 14, Kit.INK, 600);
        lab.setPadding(dp(8), 0, 0, 0);
        chip.addView(lab);
        chip.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) { openChat(STARTERS[k]); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1f);
        lp.setMargins(dp(6), dp(5), dp(6), dp(5));
        row.addView(chip, lp);
      }
      col.addView(row);
    }
    View box = boxCard();
    if (box != null) {
      col.addView(Kit.space(this, 14));
      col.addView(box);
    }
    f.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    f.addView(composerBar(false), composerLp());
    return f;
  }

  private FrameLayout.LayoutParams composerLp() {
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
    lp.gravity = Gravity.BOTTOM;
    lp.setMargins(dp(18), 0, dp(18), dp(104));
    return lp;
  }

  private View composerBar(final boolean inChat) {
    LinearLayout pill = Kit.row(this);
    pill.setBackground(Kit.bg(0xF7FFFFFF, 29, this));
    pill.setElevation(dp(14));
    pill.setPadding(dp(7), dp(7), dp(7), dp(7));
    pill.setGravity(Gravity.CENTER_VERTICAL);

    FrameLayout mic = new FrameLayout(this);
    mic.setBackground(Kit.grad(22, this));
    View mi = new Kit.Icon(this, Kit.P_MIC, 20, Color.WHITE);
    FrameLayout.LayoutParams milp = new FrameLayout.LayoutParams(dp(20), dp(20));
    milp.gravity = Gravity.CENTER;
    mic.addView(mi, milp);
    mic.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { startVoice(); }
    });
    pill.addView(mic, new LinearLayout.LayoutParams(dp(44), dp(44)));

    composer = new EditText(this);
    composer.setHint("اكتبي…");
    composer.setTextSize(15);
    composer.setTextColor(Kit.INK);
    composer.setHintTextColor(Kit.INK40);
    composer.setTypeface(Kit.font(this, 400));
    composer.setBackground(null);
    composer.setPadding(dp(12), 0, dp(12), 0);
    composer.setSingleLine(true);
    composer.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
    pill.addView(composer, clp);

    FrameLayout plus = new FrameLayout(this);
    View pi = new Kit.Icon(this, Kit.P_PLUS, 22, Kit.INK60);
    FrameLayout.LayoutParams plp2 = new FrameLayout.LayoutParams(dp(22), dp(22));
    plp2.gravity = Gravity.CENTER;
    plus.addView(pi, plp2);
    plus.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { send(composer.getText().toString()); }
    });
    pill.addView(plus, new LinearLayout.LayoutParams(dp(40), dp(44)));
    return pill;
  }

  // ---------- chat ----------
  private void openChat(String seed) {
    tab = 2;
    paintBar(2);
    content.removeAllViews();
    content.addView(chatScreen());
    if (seed != null && seed.length() > 0) {
      composer.setText(seed);
      send(seed);
    }
  }

  private LinearLayout chatList;
  private ScrollView chatScroll;

  private View chatScreen() {
    FrameLayout f = new FrameLayout(this);
    LinearLayout col = Kit.col(this);
    col.setBackgroundColor(Kit.SURFACE);

    LinearLayout nav = Kit.row(this);
    nav.setPadding(dp(20), dp(18), dp(20), dp(12));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { show(0); }
    });
    nav.addView(back);
    nav.addView(Kit.space(this, 10));
    Kit.Heart h = new Kit.Heart(this);
    nav.addView(h, new LinearLayout.LayoutParams(dp(30), dp(30)));
    nav.addView(Kit.space(this, 10));
    LinearLayout names = Kit.col(this);
    names.addView(Kit.text(this, "توتو", 17, Kit.INK, 700));
    names.addView(Kit.text(this, "بتسمعك", 12, Kit.PRIMARY, 600));
    nav.addView(names);
    col.addView(nav);

    chatScroll = new ScrollView(this);
    chatScroll.setFillViewport(true);
    chatList = Kit.col(this);
    chatList.setGravity(Gravity.BOTTOM);
    chatList.setPadding(dp(20), dp(6), dp(20), dp(120));
    chatScroll.addView(chatList, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    col.addView(chatScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

    f.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    f.addView(composerBar(true), composerLp());
    renderChat();
    return f;
  }

  private void renderChat() {
    if (chatList == null) return;
    chatList.removeAllViews();
    chatList.addView(chip("النهاردة"));
    for (int i = 0; i < chat.length(); i++) {
      JSONObject m = chat.optJSONObject(i);
      if (m == null) continue;
      boolean mine = "user".equals(m.optString("role"));
      chatList.addView(bubble(m.optString("content"), mine));
      JSONObject card = m.optJSONObject("card");
      if (card != null) chatList.addView(cardView(card));
    }
    if (chat.length() == 0) {
      chatList.addView(bubble("أهلاً يا توتو. أنا معاك على طول.", false));
    }
    chatScroll.post(new Runnable() {
      public void run() { chatScroll.fullScroll(View.FOCUS_DOWN); }
    });
  }

  private View chip(String s) {
    TextView t = Kit.text(this, s, 12, Kit.PRIMARY, 600, Gravity.CENTER);
    t.setBackground(Kit.bg(Kit.TINT, 14, this));
    t.setPadding(dp(14), dp(6), dp(14), dp(6));
    LinearLayout wrap = Kit.row(this);
    wrap.setGravity(Gravity.CENTER);
    wrap.addView(t);
    wrap.setPadding(0, dp(6), 0, dp(10));
    return wrap;
  }

  private View bubble(String text, boolean mine) {
    TextView t = Kit.text(this, text, 16, mine ? Color.WHITE : Kit.INK, 400);
    t.setBackground(mine ? Kit.grad(20, this) : Kit.bg(Kit.TINT, 20, this));
    t.setPadding(dp(16), dp(12), dp(16), dp(12));
    t.setMaxWidth(dp(280));
    LinearLayout row = Kit.row(this);
    row.setGravity(mine ? Gravity.LEFT : Gravity.RIGHT);
    row.setPadding(0, dp(4), 0, dp(4));
    row.addView(t);
    return row;
  }

  private View cardView(JSONObject c) {
    LinearLayout card = Kit.col(this);
    card.setBackground(Kit.bg(0xFFE8DEFF, 24, this));
    card.setPadding(dp(16), dp(14), dp(16), dp(14));
    LinearLayout head = Kit.row(this);
    head.addView(new Kit.Icon(this, Kit.P_BELL, 14, Kit.DEEP));
    TextView lab = Kit.text(this, c.optString("label", "تذكير"), 12, Kit.DEEP, 700);
    lab.setPadding(dp(6), 0, 0, 0);
    head.addView(lab);
    card.addView(head);
    card.addView(Kit.text(this, c.optString("title", ""), 17, Kit.INK, 700));
    card.addView(Kit.text(this, c.optString("detail", ""), 13, Kit.INK60, 400));
    card.addView(Kit.space(this, 8));
    LinearLayout btns = Kit.row(this);
    TextView ok = Kit.primaryButton(this, "تمام", null);
    ok.setTextSize(13);
    ok.setPadding(dp(18), dp(8), dp(18), dp(8));
    TextView ch = Kit.tonalButton(this, "غيّري", null);
    ch.setTextSize(13);
    ch.setPadding(dp(16), dp(8), dp(16), dp(8));
    btns.addView(ok);
    btns.addView(Kit.space(this, 8));
    btns.addView(ch);
    card.addView(btns);
    LinearLayout wrap = Kit.row(this);
    wrap.setGravity(Gravity.RIGHT);
    wrap.setPadding(0, dp(4), 0, dp(6));
    wrap.addView(card, new LinearLayout.LayoutParams(dp(272), ViewGroup.LayoutParams.WRAP_CONTENT));
    return wrap;
  }

  private void send(String text) {
    final String msg = text == null ? "" : text.trim();
    if (msg.length() == 0) return;
    if (composer != null) composer.setText("");
    JSONObject m = new JSONObject();
    try { m.put("role", "user"); m.put("content", msg); } catch (Throwable t) { }
    chat.put(m);
    saveChat();
    if (tab != 2) openChat(null);
    renderChat();
    if (presence != null) presence.state(Kit.Presence.THINK);
    JSONArray hist = new JSONArray();
    try {
      int from = Math.max(0, chat.length() - 12);
      for (int i = from; i < chat.length(); i++) {
        JSONObject o = chat.getJSONObject(i);
        JSONObject h = new JSONObject();
        h.put("role", o.optString("role"));
        h.put("content", o.optString("content"));
        hist.put(h);
      }
    } catch (Throwable t) { }
    Ai.ask(hist, new Ai.Cb() {
      public void done(String reply, JSONObject card) {
        try {
          JSONObject a = new JSONObject();
          a.put("role", "assistant");
          a.put("content", reply);
          if (card != null) a.put("card", card);
          chat.put(a);
          saveChat();
          renderChat();
          if (presence != null) presence.state(Kit.Presence.SPEAK);
          speak(reply);
          new Handler().postDelayed(new Runnable() {
            public void run() { if (presence != null) presence.state(Kit.Presence.SILENT); }
          }, 2600);
        } catch (Throwable t) { }
      }
    });
  }

  private void loadChat() {
    try { chat = new JSONArray(Core.get("chat", "[]")); } catch (Throwable t) { chat = new JSONArray(); }
  }

  private void saveChat() {
    try {
      while (chat.length() > 60) chat.remove(0);
      Core.set("chat", chat.toString());
    } catch (Throwable t) { }
  }

  // ---------- voice ----------
  private void showVoiceLayer() {
    voiceLayer = new FrameLayout(this);
    voiceLayer.setBackgroundColor(Kit.SURFACE);
    voiceLayer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(40), dp(24), dp(40));
    View x = new Kit.Icon(this, Kit.P_X, 22, Kit.INK);
    x.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { closeVoice(); }
    });
    col.addView(x);
    TextView chip = Kit.text(this, "بتسمعك", 13, Kit.PRIMARY, 600, Gravity.CENTER);
    chip.setBackground(Kit.bg(Kit.L100, 14, this));
    chip.setGravity(Gravity.CENTER);
    chip.setPadding(dp(16), dp(7), dp(16), dp(9));
    chip.setIncludeFontPadding(false);
    LinearLayout chipWrap = Kit.row(this);
    chipWrap.setGravity(Gravity.CENTER);
    chipWrap.addView(chip);
    col.addView(chipWrap);
    Kit.Presence p = new Kit.Presence(this);
    FrameLayout ph = new FrameLayout(this);
    FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(184), dp(184));
    plp.gravity = Gravity.CENTER;
    ph.addView(p, plp);
    col.addView(ph, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(240)));
    p.state(Kit.Presence.LISTEN);
    final TextView heard = Kit.text(this, "", 16, Kit.INK, 400, Gravity.CENTER);
    heard.setGravity(Gravity.CENTER);
    heard.setBackground(Kit.bg(Kit.TINT, 20, this));
    heard.setPadding(dp(16), dp(12), dp(16), dp(12));
    col.addView(heard);
    col.addView(Kit.space(this, 24));
    FrameLayout mic = new FrameLayout(this);
    mic.setBackground(Kit.grad(36, this));
    View mi = new Kit.Icon(this, Kit.P_MIC, 30, Color.WHITE);
    FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(dp(30), dp(30));
    mlp.gravity = Gravity.CENTER;
    mic.addView(mi, mlp);
    LinearLayout mw = Kit.row(this);
    mw.setGravity(Gravity.CENTER);
    mw.addView(mic, new LinearLayout.LayoutParams(dp(72), dp(72)));
    col.addView(mw);
    TextView hint = Kit.text(this, "سيبها وارفعي صباعك تبعتي", 12, Kit.INK40, 400, Gravity.CENTER);
    hint.setGravity(Gravity.CENTER);
    col.addView(hint);
    voiceLayer.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.addView(voiceLayer);
    voiceHeard = heard;
  }

  private TextView voiceHeard;

  private void closeVoice() {
    listening = false;
    try { if (sr != null) sr.stopListening(); } catch (Throwable t) { }
    if (voiceLayer != null) { root.removeView(voiceLayer); voiceLayer = null; }
    if (presence != null) presence.state(Kit.Presence.SILENT);
  }

  private void startVoice() {
    try {
      if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 21);
        return;
      }
      showVoiceLayer();
      if (sr == null) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { closeVoice(); toast("الصوت مش متاح على التليفون ده"); return; }
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(new RecognitionListener() {
          public void onReadyForSpeech(Bundle b) { }
          public void onBeginningOfSpeech() { }
          public void onRmsChanged(float v) { }
          public void onBufferReceived(byte[] b) { }
          public void onEndOfSpeech() { }
          public void onError(int e) { if (listening) { closeVoice(); toast("مسمعتش، جرّبي تاني"); } }
          public void onResults(Bundle b) {
            String t = first(b);
            closeVoice();
            if (t != null && t.length() > 0) send(t);
          }
          public void onPartialResults(Bundle b) {
            String t = first(b);
            if (t != null && voiceHeard != null) voiceHeard.setText(t);
          }
          public void onEvent(int e, Bundle b) { }
        });
      }
      Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
      i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
      i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
      i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
      i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
      sr.startListening(i);
      listening = true;
    } catch (Throwable t) {
      closeVoice();
      toast("الصوت مش متاح على التليفون ده");
    }
  }

  private String first(Bundle b) {
    try {
      ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      if (r != null && r.size() > 0) return r.get(0);
    } catch (Throwable t) { }
    return null;
  }

  private void speak(String s) {
    try {
      if (tts == null) {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
          public void onInit(int st) {
            try { tts.setLanguage(new Locale("ar", "EG")); } catch (Throwable t) { }
          }
        });
      }
      tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "toto");
    } catch (Throwable t) { }
  }

  protected void onPause() {
    super.onPause();
    stopSong();
  }

  protected void onDestroy() {
    try { if (sr != null) sr.destroy(); } catch (Throwable t) { }
    try { if (tts != null) tts.shutdown(); } catch (Throwable t) { }
    super.onDestroy();
  }

  private void toast(String s) {
    try { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
  }

  private void askPermission() {
    try {
      if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 20);
      }
    } catch (Throwable t) { }
  }

  // ---------- story ----------
  private View storyScreen() {
    FrameLayout f = new FrameLayout(this);
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(20), dp(22), dp(20), dp(110));
    JSONObject s = null;
    try {
      String js = Core.get("story", "");
      if (js.length() > 2) s = new JSONObject(js);
    } catch (Throwable t) { }

    Kit.Segments segs = new Kit.Segments(this);
    segs.set(3, 0);
    col.addView(segs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));
    col.addView(Kit.space(this, 18));

    if (s == null) {
      col.addView(Kit.markTile(this, 56));
      col.addView(Kit.space(this, 18));
      col.addView(Kit.text(this, "لسه مفيش ستوري", 22, Kit.INK, 600));
      col.addView(Kit.text(this, "أول ما محمد ينزّل واحدة هتلاقيها هنا.", 14, Kit.INK60, 400));
      col.addView(Kit.space(this, 30));
      col.addView(memoriesBlock());
      f.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      return f;
    }

    final String kind = s.optString("kind", "image");
    final String mediaUrl = s.optString("media", "");
    FrameLayout media = new FrameLayout(this);
    media.setBackground(Kit.bg(Kit.L100, 28, this));
    media.setClipToOutline(true);
    ImageView iv = new ImageView(this);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    Bitmap bm = loadStoryImage();
    if (bm != null) iv.setImageBitmap(bm);
    media.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    if ("video".equals(kind)) {
      File vf = new File(getFilesDir(), "media/story.mp4");
      String src = vf.exists() ? vf.getAbsolutePath() : mediaUrl;
      if (src != null && src.length() > 0) {
        try {
          android.widget.VideoView vv = new android.widget.VideoView(this);
          vv.setVideoPath(src);
          vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
            public void onPrepared(android.media.MediaPlayer mp) {
              try { mp.setLooping(true); } catch (Throwable t) { }
            }
          });
          media.addView(vv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
          vv.start();
        } catch (Throwable t) { }
      }
    }
    LinearLayout.LayoutParams mlp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(330));
    mlp2.setMargins(0, 0, 0, dp(18));
    col.addView(media, mlp2);

    TextView word = Kit.text(this, s.optString("word", ""), 30, Kit.INK, 700, Gravity.CENTER);
    word.setGravity(Gravity.CENTER);
    col.addView(word);
    col.addView(Kit.space(this, 14));

    LinearLayout song = Kit.row(this);
    song.setBackground(Kit.bg(Kit.TINT, 20, this));
    song.setPadding(dp(14), dp(12), dp(14), dp(12));
    FrameLayout pl = new FrameLayout(this);
    pl.setBackground(Kit.grad(16, this));
    View ic = new Kit.Icon(this, Kit.P_PLAY, 14, Color.WHITE, true);
    FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(14), dp(14));
    ilp.gravity = Gravity.CENTER;
    pl.addView(ic, ilp);
    song.addView(pl, new LinearLayout.LayoutParams(dp(34), dp(34)));
    LinearLayout meta = Kit.col(this);
    meta.setPadding(dp(10), 0, 0, 0);
    meta.addView(Kit.text(this, s.optString("song", "من غير أغنية"), 15, Kit.INK, 600));
    meta.addView(Kit.text(this, s.optString("artist", "توتو"), 12, Kit.INK60, 400));
    song.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    final String songUrl = s.optString("songUrl", "");
    if (songUrl.length() > 0) {
      final boolean[] on = {false};
      final TextView playBtn = Kit.text(this, "شغّلي", 12, Kit.DEEP, 600, Gravity.CENTER);
      playBtn.setBackground(Kit.bg(Kit.L100, 14, this));
      playBtn.setPadding(dp(12), dp(7), dp(12), dp(9));
      playBtn.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) {
          if (on[0]) { stopSong(); playBtn.setText("شغّلي"); on[0] = false; }
          else { playSong(songUrl); playBtn.setText("وقفي"); on[0] = true; }
        }
      });
      song.addView(playBtn);
      playSong(songUrl);
    }
    col.addView(song);
    col.addView(Kit.space(this, 22));

    final LinearLayout heartWrap = Kit.row(this);
    heartWrap.setGravity(Gravity.CENTER);
    Kit.Heart heart = new Kit.Heart(this);
    FrameLayout disc = new FrameLayout(this);
    disc.setBackground(Kit.bg(Kit.L100, 30, this));
    FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(dp(30), dp(30));
    hlp.gravity = Gravity.CENTER;
    disc.addView(heart, hlp);
    heartWrap.addView(disc, new LinearLayout.LayoutParams(dp(58), dp(58)));
    disc.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        try {
          JSONObject cur = new JSONObject(Core.get("story", "{}"));
          JSONObject p = new JSONObject();
          p.put("story", cur.optString("id", ""));
          Net.publish("seen", p);
        } catch (Throwable t) { }
        Core.set("story_seen", "1");
        toast("وصلت ♥");
        v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(140).withEndAction(new Runnable() {
          public void run() { }
        }).start();
      }
    });
    col.addView(heartWrap);
    col.addView(Kit.space(this, 30));
    col.addView(memoriesBlock());
    f.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    return f;
  }

  private void playSong(String url) {
    try {
      stopSong();
      songPlaying = url;
      songPlayer = new android.media.MediaPlayer();
      songPlayer.setDataSource(url);
      songPlayer.setLooping(true);
      songPlayer.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
        public void onPrepared(android.media.MediaPlayer mp) {
          try { mp.start(); } catch (Throwable t) { }
        }
      });
      songPlayer.prepareAsync();
    } catch (Throwable t) { stopSong(); }
  }

  private void stopSong() {
    try {
      if (songPlayer != null) { songPlayer.release(); }
    } catch (Throwable t) { }
    songPlayer = null;
    songPlaying = "";
  }

  private Bitmap loadStoryImage() {
    try {
      File f = new File(getFilesDir(), "media/story.jpg");
      if (f.exists()) return BitmapFactory.decodeFile(f.getAbsolutePath());
    } catch (Throwable t) { }
    return null;
  }

  // ---------- conversations ----------
  private View chatsScreen() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "المحادثات", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 18));
    LinearLayout pinned = Kit.row(this);
    pinned.setBackground(Kit.card(28, this));
    pinned.setPadding(dp(16), dp(14), dp(16), dp(14));
    Kit.Heart h = new Kit.Heart(this);
    pinned.addView(h, new LinearLayout.LayoutParams(dp(40), dp(40)));
    LinearLayout meta = Kit.col(this);
    meta.setPadding(dp(12), 0, 0, 0);
    meta.addView(Kit.text(this, "توتو", 17, Kit.INK, 700));
    meta.addView(Kit.text(this, "بتسمعك على طول", 13, Kit.INK60, 400));
    pinned.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    pinned.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { openChat(null); }
    });
    col.addView(pinned);
    col.addView(Kit.space(this, 20));
    col.addView(Kit.text(this, "محمد", 15, Kit.INK60, 600));
    col.addView(Kit.text(this, "رسايله بتوصلك كإشعار، وبتلاقيها في الستوري.", 13, Kit.INK40, 400));
    return col;
  }

  // ---------- me ----------
  private View meScreen() {
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(26), dp(24), dp(110));
    col.addView(Kit.text(this, "أنا", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 16));
    LinearLayout card = Kit.col(this);
    card.setBackground(Kit.bg(Kit.TINT, 28, this));
    card.setPadding(dp(18), dp(18), dp(18), dp(18));
    card.addView(Kit.text(this, "توتو", 22, Kit.INK, 600));
    long days = 0;
    try { days = J.daysBetween(Core.start(), J.today()); } catch (Throwable t) { }
    card.addView(Kit.text(this, "مع بعض من " + (days > 0 ? days + " يوم" : "بدري"), 13, Kit.INK60, 400));
    col.addView(card);
    col.addView(Kit.space(this, 18));

    final TextView codeRow = Kit.text(this, Secret.masked(), 13, Kit.INK40, 400);
    final boolean[] shown = {false};
    LinearLayout codeItem = Kit.row(this);
    codeItem.setBackground(Kit.bg(Kit.SURFACE, 20, this));
    codeItem.setPadding(dp(6), dp(16), dp(6), dp(16));
    codeItem.addView(Kit.text(this, "كود التوتو", 16, Kit.INK, 600), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    codeItem.addView(codeRow);
    codeItem.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        if (shown[0]) { codeRow.setText(Secret.masked()); shown[0] = false; return; }
        codeRow.setText(Secret.code());
        shown[0] = true;
        new Handler().postDelayed(new Runnable() {
          public void run() {
            if (shown[0]) { codeRow.setText(Secret.masked()); shown[0] = false; }
          }
        }, 6000);
      }
    });
    col.addView(codeItem);
    col.addView(rowItem("غيّر الكود", "", new View.OnClickListener() {
      public void onClick(View v) {
        Secret.clear();
        root.removeAllViews();
        showPair();
      }
    }));
    col.addView(rowItem("الإشعارات", "شغالة", new View.OnClickListener() {
      public void onClick(View v) { toast("الإشعارات بتوصل من إعدادات التليفون"); }
    }));
    col.addView(rowItem("عدّاد الأيام", "من أول يوم", new View.OnClickListener() {
      public void onClick(View v) { openDays(); }
    }));
    col.addView(rowItem("المناسبات", occCount(), new View.OnClickListener() {
      public void onClick(View v) { openOccasions(); }
    }));
    col.addView(rowItem("ألعاب", "حجر ورقة مقص · خمّني", new View.OnClickListener() {
      public void onClick(View v) { openGames(); }
    }));
    col.addView(rowItem("التحديث", "الإصدار " + U.appVer(this), new View.OnClickListener() {
      public void onClick(View v) { checkUpdate(); }
    }));
    return col;
  }

  private View rowItem(String title, String value, View.OnClickListener l) {
    LinearLayout row = Kit.row(this);
    row.setBackground(Kit.bg(Kit.SURFACE, 20, this));
    row.setPadding(dp(6), dp(16), dp(6), dp(16));
    row.addView(Kit.text(this, title, 16, Kit.INK, 600), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    row.addView(Kit.text(this, value, 13, Kit.INK40, 400));
    row.setOnClickListener(l);
    return row;
  }

  private void checkUpdate() {
    Update.check(this, new Update.Cb() {
      public void done(boolean newer, int version, String url) {
        if (newer && url.length() > 0) Update.open(Home.this, url);
        else toast("إنتي على آخر إصدار");
      }
    });
  }

  // ---------- صندوق النهاردة ----------
  private View boxCard() {
    Store.Box b = null;
    try { b = Store.get(this).boxFor(J.today()); } catch (Throwable t) { }
    if (b == null) return null;
    final Store.Box box = b;
    LinearLayout card = Kit.row(this);
    card.setBackground(Kit.card(24, this));
    card.setPadding(dp(16), dp(14), dp(16), dp(14));
    card.addView(new Kit.Icon(this, Kit.P_GIFT, 20, Kit.DEEP));
    LinearLayout meta = Kit.col(this);
    meta.setPadding(dp(10), 0, 0, 0);
    boolean open = J.parseTime(box.openAt).getTimeInMillis() <= J.now();
    String state = open ? (box.openedAt > 0 ? "فتحتيه" : "مستنيكي") : "يفتح " + J.time12(box.openAt);
    meta.addView(Kit.text(this, "صندوق النهاردة · " + state, 14, Kit.INK, 600));
    card.setMinimumHeight(dp(60));
    card.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    card.addView(new Kit.Icon(this, Kit.P_BACK, 18, Kit.INK40));
    card.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { openBox(box); }
    });
    return card;
  }

  private void openBox(final Store.Box b) {
    boolean open = J.parseTime(b.openAt).getTimeInMillis() <= J.now();
    content.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { show(0); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 18));
    col.addView(Kit.text(this, "صندوق النهاردة", 34, Kit.INK, 700));
    col.addView(Kit.text(this, J.arabicDate(b.date), 13, Kit.INK40, 400));
    col.addView(Kit.space(this, 20));
    if (!open) {
      col.addView(Kit.text(this, "لسه مقفول. بيفتح " + J.time12(b.openAt) + ".", 16, Kit.INK60, 400));
      content.addView(col);
      return;
    }
    LinearLayout card = Kit.col(this);
    card.setBackground(Kit.card(28, this));
    card.setPadding(dp(20), dp(20), dp(20), dp(20));
    card.addView(Kit.text(this, b.body, 17, Kit.INK, 400));
    col.addView(card);
    col.addView(Kit.space(this, 20));
    TextView done = Kit.primaryButton(this, "قريته", new View.OnClickListener() {
      public void onClick(View v) { show(0); }
    });
    col.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    content.addView(col);
    try {
      if (b.openedAt == 0) {
        Store.get(this).markOpened(b.id, J.now());
        JSONObject p = new JSONObject();
        p.put("box", b.id);
        p.put("when", J.now());
        Net.publish("ack", p);
      }
    } catch (Throwable t) { }
  }

  // ---------- ذكريات ----------
  private View memoriesBlock() {
    LinearLayout block = Kit.col(this);
    block.addView(Kit.text(this, "ذكريات", 22, Kit.INK, 600));
    block.addView(Kit.space(this, 12));
    List<Store.Mem> mems = null;
    try { mems = Store.get(this).mems(); } catch (Throwable t) { }
    if (mems == null || mems.isEmpty()) {
      block.addView(Kit.text(this, "لسه مفيش ذكريات. أول صورة تبعتها هتظهر هنا.", 13, Kit.INK40, 400));
      return block;
    }
    LinearLayout row = null;
    for (int i = 0; i < mems.size() && i < 6; i++) {
      if (i % 2 == 0) { row = Kit.row(this); block.addView(row); }
      Store.Mem m = mems.get(i);
      LinearLayout cell = Kit.col(this);
      FrameLayout tile = new FrameLayout(this);
      tile.setBackground(Kit.bg(Kit.L100, 20, this));
      ImageView iv = new ImageView(this);
      iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
      try {
        if (m.path != null && m.path.length() > 0) {
          Bitmap bm = BitmapFactory.decodeFile(m.path);
          if (bm != null) iv.setImageBitmap(bm);
        }
      } catch (Throwable t) { }
      tile.setClipToOutline(true);
      tile.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      cell.addView(tile, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));
      if (m.caption != null && m.caption.length() > 0) {
        TextView cap = Kit.text(this, m.caption, 12, Kit.INK60, 400);
        cap.setMaxLines(1);
        cell.addView(cap);
      }
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      lp.setMargins(dp(5), dp(5), dp(5), dp(5));
      row.addView(cell, lp);
    }
    try {
      int shown = Math.min(mems.size(), 6);
      if (shown % 2 == 1) {
        View filler = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
        lp.setMargins(dp(5), 0, dp(5), 0);
        row.addView(filler, lp);
      }
    } catch (Throwable t) { }
    return block;
  }

  // ---------- عدّاد الأيام ----------
  private void openDays() {
    content.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { show(3); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 24));
    long days = 0;
    try { days = J.daysBetween(Core.start(), J.today()); } catch (Throwable t) { }
    TextView big = Kit.text(this, String.valueOf(Math.max(days, 0)), 72, Kit.DEEP, 700, Gravity.CENTER);
    big.setGravity(Gravity.CENTER);
    col.addView(big);
    TextView sub = Kit.text(this, "يوم مع بعض", 17, Kit.INK60, 600, Gravity.CENTER);
    sub.setGravity(Gravity.CENTER);
    col.addView(sub);
    col.addView(Kit.space(this, 10));
    col.addView(Kit.text(this, "من " + J.arabicDate(Core.start()), 13, Kit.INK40, 400, Gravity.CENTER));
    col.addView(Kit.space(this, 24));
    LinearLayout card = Kit.col(this);
    card.setBackground(Kit.bg(Kit.TINT, 24, this));
    card.setPadding(dp(18), dp(16), dp(18), dp(16));
    card.addView(Kit.text(this, "عيد ميلادها", 13, Kit.INK60, 600));
    card.addView(Kit.text(this, birthdayText(), 17, Kit.INK, 600));
    col.addView(card);
    content.addView(col);
  }

  private String birthdayText() {
    try {
      Calendar now = Calendar.getInstance();
      Calendar b = J.parse(Core.bday());
      Calendar next = (Calendar) b.clone();
      next.set(Calendar.YEAR, now.get(Calendar.YEAR));
      if (next.getTimeInMillis() < now.getTimeInMillis() - 86400000L) next.set(Calendar.YEAR, now.get(Calendar.YEAR) + 1);
      long d = Math.round((next.getTimeInMillis() - now.getTimeInMillis()) / 86400000.0);
      return J.shortDate(Core.bday()) + " — فاضل " + d + " يوم";
    } catch (Throwable t) { return ""; }
  }

  // ---------- ألعاب ----------
  private void openGames() {
    content.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { show(3); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 18));
    col.addView(Kit.text(this, "ألعاب", 34, Kit.INK, 700));
    col.addView(Kit.text(this, "حاجة صغيرة نلعبها سوا.", 13, Kit.INK60, 400));
    col.addView(Kit.space(this, 20));
    col.addView(gameCard("حجر ورقة مقص", "اختاري وأنا هختار", new View.OnClickListener() {
      public void onClick(View v) { openGame(); }
    }));
    col.addView(Kit.space(this, 10));
    col.addView(gameCard("خمّني", "بفكر في رقم من ١ لـ٢٠", new View.OnClickListener() {
      public void onClick(View v) { openGuess(); }
    }));
    content.addView(col);
  }

  private View gameCard(String title, String sub, View.OnClickListener l) {
    LinearLayout card = Kit.row(this);
    card.setBackground(Kit.bg(Kit.TINT, 22, this));
    card.setPadding(dp(16), dp(16), dp(16), dp(16));
    card.addView(new Kit.Heart(this), new LinearLayout.LayoutParams(dp(26), dp(26)));
    LinearLayout meta = Kit.col(this);
    meta.setPadding(dp(10), 0, 0, 0);
    meta.addView(Kit.text(this, title, 16, Kit.INK, 600));
    meta.addView(Kit.text(this, sub, 12, Kit.INK60, 400));
    card.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    card.addView(new Kit.Icon(this, Kit.P_BACK, 18, Kit.INK40));
    card.setOnClickListener(l);
    return card;
  }

  private void openGuess() {
    content.removeAllViews();
    final int secret = 1 + (int) (Math.random() * 20);
    final int[] tries = {0};
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { openGames(); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 18));
    col.addView(Kit.text(this, "خمّني", 34, Kit.INK, 700));
    col.addView(Kit.text(this, "بفكر في رقم من ١ لـ٢٠.", 13, Kit.INK60, 400));
    col.addView(Kit.space(this, 18));
    final TextView out = Kit.text(this, "اكتبي تخمينك", 17, Kit.INK, 600, Gravity.CENTER);
    out.setGravity(Gravity.CENTER);
    out.setBackground(Kit.bg(Kit.TINT, 24, this));
    out.setPadding(dp(16), dp(22), dp(16), dp(22));
    col.addView(out);
    col.addView(Kit.space(this, 16));
    final EditText in = new EditText(this);
    in.setHint("رقم من ١ لـ٢٠");
    in.setTextSize(18);
    in.setTextColor(Kit.INK);
    in.setHintTextColor(Kit.INK40);
    in.setGravity(Gravity.CENTER);
    in.setInputType(InputType.TYPE_CLASS_NUMBER);
    in.setBackground(Kit.bg(Kit.TINT, 20, this));
    in.setPadding(dp(16), dp(12), dp(16), dp(12));
    col.addView(in, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
    col.addView(Kit.space(this, 12));
    TextView go = Kit.primaryButton(this, "خمّني", new View.OnClickListener() {
      public void onClick(View v) {
        int g;
        try { g = Integer.parseInt(in.getText().toString().trim()); } catch (Throwable t) { return; }
        tries[0]++;
        if (g == secret) out.setText("أيوه! هو " + secret + " — خمّيتيها في " + tries[0] + " محاولة ♥");
        else if (g < secret) out.setText("لأ، أكبر من " + g);
        else out.setText("لأ، أصغر من " + g);
        in.setText("");
      }
    });
    col.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
    content.addView(col);
  }

  // ---------- لعبة ----------
  private void openGame() {
    content.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { openGames(); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 18));
    col.addView(Kit.text(this, "حجر ورقة مقص", 34, Kit.INK, 700));
    col.addView(Kit.text(this, "اختاري، وأنا هختار.", 13, Kit.INK60, 400));
    col.addView(Kit.space(this, 24));
    final TextView out = Kit.text(this, "يلا نلعب", 17, Kit.INK, 600, Gravity.CENTER);
    out.setGravity(Gravity.CENTER);
    out.setBackground(Kit.bg(Kit.TINT, 24, this));
    out.setPadding(dp(16), dp(24), dp(16), dp(24));
    col.addView(out);
    col.addView(Kit.space(this, 20));
    String[] names = {"حجر", "ورقة", "مقص"};
    LinearLayout row = Kit.row(this);
    for (int i = 0; i < 3; i++) {
      final int pick = i;
      TextView b = Kit.tonalButton(this, names[i], new View.OnClickListener() {
        public void onClick(View v) {
          String[] n = {"حجر", "ورقة", "مقص"};
          int me = pick;
          int her = (int) (Math.random() * 3);
          String res = (me == her) ? "تعادل" : (((me + 1) % 3 == her) ? "أنا كسبت" : "إنتي كسبتي");
          out.setText("إنتي " + n[me] + " وأنا " + n[her] + " — " + res);
        }
      });
      b.setTextSize(15);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
      lp.setMargins(dp(4), 0, dp(4), 0);
      row.addView(b, lp);
    }
    col.addView(row);
    content.addView(col);
  }

  // ---------- المناسبات ----------
  private String occCount() {
    try {
      JSONArray a = new JSONArray(Core.get("occasions", "[]"));
      return a.length() == 0 ? "مفيش" : a.length() + " مناسبة";
    } catch (Throwable t) { return "مفيش"; }
  }

  private void openOccasions() {
    content.removeAllViews();
    LinearLayout col = Kit.col(this);
    col.setPadding(dp(24), dp(24), dp(24), dp(40));
    View back = new Kit.Icon(this, Kit.P_BACK, 22, Kit.INK);
    back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { show(3); }
    });
    col.addView(back);
    col.addView(Kit.space(this, 18));
    col.addView(Kit.text(this, "المناسبات", 34, Kit.INK, 700));
    col.addView(Kit.space(this, 16));
    JSONArray arr = null;
    try { arr = new JSONArray(Core.get("occasions", "[]")); } catch (Throwable t) { }
    if (arr == null || arr.length() == 0) {
      col.addView(Kit.text(this, "لسه مفيش مناسبات. محمد يضيفها من تطبيق الأدمن.", 13, Kit.INK40, 400));
      ScrollView sv0 = new ScrollView(this);
      sv0.addView(col);
      content.addView(sv0);
      return;
    }
    for (int i = 0; i < arr.length(); i++) {
      JSONObject o = arr.optJSONObject(i);
      if (o == null) continue;
      String date = o.optString("date", "");
      LinearLayout card = Kit.row(this);
      card.setBackground(Kit.bg(Kit.TINT, 20, this));
      card.setPadding(dp(16), dp(14), dp(16), dp(14));
      card.addView(new Kit.Icon(this, Kit.P_CAL, 20, Kit.DEEP));
      LinearLayout meta = Kit.col(this);
      meta.setPadding(dp(10), 0, 0, 0);
      meta.addView(Kit.text(this, o.optString("title", ""), 16, Kit.INK, 600));
      meta.addView(Kit.text(this, J.arabicDate(date), 12, Kit.INK60, 400));
      card.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      card.addView(Kit.text(this, daysTo(date), 13, Kit.DEEP, 600));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      lp.setMargins(0, dp(4), 0, dp(4));
      col.addView(card, lp);
    }
    ScrollView sv = new ScrollView(this);
    sv.addView(col);
    content.addView(sv);
  }

  private String daysTo(String date) {
    try {
      long d = J.daysBetween(J.today(), date);
      if (d == 0) return "النهاردة";
      if (d < 0) return "فاتت";
      return "فاضل " + d + " يوم";
    } catch (Throwable t) { return ""; }
  }
}
