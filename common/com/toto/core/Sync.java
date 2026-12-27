package com.toto.core;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class Sync extends Service {
  public static volatile boolean running = false;
  private Thread worker;
  private volatile boolean alive = true;
  private static int icon = android.R.drawable.ic_dialog_info;

  public static void setIcon(int res) { icon = res; }

  public static void start(Context c) {
    try {
      Intent i = new Intent(c, Sync.class);
      if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
      else c.startService(i);
    } catch (Throwable t) { }
  }

  public IBinder onBind(Intent i) { return null; }

  public int onStartCommand(Intent intent, int flags, int startId) {
    try {
      Notif.channels(this);
      startForeground(77, Notif.quiet(this, "معاك على طول ♥", icon));
    } catch (Throwable t) { }
    if (worker == null || !worker.isAlive()) {
      alive = true;
      running = true;
      worker = new Thread(new Runnable() { public void run() { loop(); } });
      worker.start();
    }
    return START_STICKY;
  }

  private void loop() {
    long backoff = 2000;
    while (alive) {
      try {
        listen();
        backoff = 2000;
      } catch (Throwable t) { }
      if (!alive) break;
      try { Thread.sleep(backoff); } catch (Throwable t) { return; }
      backoff = Math.min(backoff * 2, 60000);
    }
  }

  private void listen() throws Exception {
    long since = Core.prefs().getLong("lastMsg", 0);
    String url = Cfg.RELAY + "/" + Secret.topic() + "/json?poll=0&since=" + (since > 0 ? since : 0);
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(20000);
    c.setReadTimeout(0);
    if (c.getResponseCode() != 200) { c.disconnect(); throw new Exception("bad code"); }
    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
    String line;
    while (alive && (line = r.readLine()) != null) {
      try {
        JSONObject o = new JSONObject(line);
        if (!"message".equals(o.optString("event", ""))) continue;
        long t = o.optLong("time", 0);
        if (t > since) {
          since = t;
          Core.prefs().edit().putLong("lastMsg", t).apply();
        }
        String msg = o.optString("message", "");
        if (msg.length() > 0) handle(msg);
      } catch (Throwable t) { }
    }
    try { r.close(); } catch (Throwable t) { }
    c.disconnect();
  }

  private void handle(String msg) {
    try {
      JSONObject env = new JSONObject(J.dec(msg));
      String type = env.optString("t", "");
      String id = env.optString("id", "");
      String from = env.optString("from", "");
      long ts = env.optLong("ts", J.now());
      JSONObject p = env.optJSONObject("p");
      if (p == null) p = new JSONObject();
      boolean mine = Core.isHer() ? "her".equals(from) : "him".equals(from);

      if ("box".equals(type)) {
        Store.Box b = new Store.Box();
        b.id = id;
        b.date = p.optString("date", J.today());
        b.kind = p.optString("kind", "text");
        b.body = p.optString("body", "");
        b.media = p.optString("media", "");
        b.openAt = p.optString("openAt", Core.open());
        b.ts = ts;
        Store.Box old = Store.get(this).boxById(id);
        if (old != null) b.openedAt = old.openedAt;
        Store.get(this).saveBox(b);
        if (b.media.length() > 0) fetchMedia(b.id, b.media, false);
        if (Core.isHer() && !mine) {
          boolean unlocked = J.parseTime(b.openAt).getTimeInMillis() <= J.now();
          if (b.date.equals(J.today()) && unlocked) {
            Notif.show(this, 101, "صندوق النهاردة وصل", "فيه حاجة مستنياك في الصندوق ♥", icon);
          } else {
            Notif.show(this, 102, "صندوق جديد", "محمد حضّرلك صندوق " + J.shortDate(b.date), icon);
          }
        }
      } else if ("notif".equals(type)) {
        Store.Note n = new Store.Note();
        n.id = id;
        n.body = p.optString("text", "");
        n.ts = ts;
        Store.get(this).addNote(n);
        if (Core.isHer() && !mine) Notif.show(this, (int) (Math.abs(ts) % 100000), "محمد", n.body, icon);
      } else if ("settings".equals(type)) {
        if (p.has("start")) Core.set("start", p.optString("start"));
        if (p.has("bday")) Core.set("bday", p.optString("bday"));
        if (p.has("open")) Core.set("open", p.optString("open"));
        Alarms.schedule(this);
      } else if ("heart".equals(type)) {
        if (!mine) Core.addHeart(p.optInt("n", 1));
      } else if ("answer".equals(type)) {
        String q = p.optString("q", "");
        String who = p.optString("who", from);
        Core.set("ans_" + q + "_" + who, p.optString("text", ""));
        Core.set("ans_" + q + "_" + who + "_ts", String.valueOf(ts));
      } else if ("memory".equals(type)) {
        Store.Mem m = new Store.Mem();
        m.id = id;
        m.url = p.optString("media", "");
        m.caption = p.optString("caption", "");
        m.date = p.optString("date", J.today());
        m.ts = ts;
        Store.get(this).addMem(m);
        if (m.url.length() > 0) fetchMedia(m.id, m.url, true);
      } else if ("ack".equals(type)) {
        String boxId = p.optString("box", "");
        if (boxId.length() > 0) Store.get(this).markOpened(boxId, p.optLong("when", ts));
      } else if ("story".equals(type)) {
        JSONObject s = new JSONObject();
        s.put("id", id);
        s.put("word", p.optString("word", ""));
        s.put("media", p.optString("media", ""));
        s.put("kind", p.optString("kind", "image"));
        s.put("song", p.optString("song", ""));
        s.put("artist", p.optString("artist", ""));
        s.put("ts", ts);
        Core.set("story", s.toString());
        if (Core.isHer()) {
          Core.set("story_seen", "0");
          if (!mine) Notif.show(this, 301, "\u062a\u0648\u062a\u0648", "\u0646\u0632\u0644\u062a \u0633\u062a\u0648\u0631\u064a \u2665", icon);
        }
        fetchStory(p.optString("media", ""), p.optString("kind", "image"));
      } else if ("occasion".equals(type)) {
        try {
          org.json.JSONArray arr = new org.json.JSONArray(Core.get("occasions", "[]"));
          org.json.JSONArray out = new org.json.JSONArray();
          String title = p.optString("title", "");
          String date = p.optString("date", "");
          if (title.length() > 0 && date.length() > 0) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("title", title);
            o.put("date", date);
            out.put(o);
          }
          for (int i = 0; i < arr.length(); i++) {
            org.json.JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optString("title").equals(title) && o.optString("date").equals(date)) continue;
            out.put(o);
          }
          Core.set("occasions", out.toString());
          if (Core.isHer() && !mine) Notif.show(this, 401, "\u0645\u0646\u0627\u0633\u0628\u0629 \u062c\u062f\u064a\u062f\u0629", title + " \u2014 " + J.shortDate(date), icon);
          Core.fireChange();
        } catch (Throwable t) { }
      } else if ("seen".equals(type)) {
        if (!Core.isHer()) Core.set("story_seen_by_her", String.valueOf(ts));
      } else if ("hello".equals(type)) {
        if (!mine && !Core.isHer()) publishSettings();
      }
      Core.fireChange();
    } catch (Throwable t) { }
  }

  private void fetchMedia(final String id, final String url, final boolean mem) {
    new Thread(new Runnable() {
      public void run() {
        try {
          File dir = new File(getFilesDir(), "media");
          if (!dir.exists()) dir.mkdirs();
          File f = new File(dir, id + (url.indexOf(".m4a") > 0 ? ".m4a" : ".jpg"));
          if (!f.exists() && Net.download(url, f)) {
            if (mem) Store.get(Sync.this).setMemPath(id, f.getAbsolutePath());
            else Store.get(Sync.this).setMediaPath(id, f.getAbsolutePath());
            Core.fireChange();
          }
        } catch (Throwable t) { }
      }
    }).start();
  }


  private void fetchStory(final String url, final String kind) {
    if (url == null || url.length() == 0) return;
    new Thread(new Runnable() {
      public void run() {
        try {
          File dir = new File(getFilesDir(), "media");
          if (!dir.exists()) dir.mkdirs();
          File f = new File(dir, "video".equals(kind) ? "story.mp4" : "story.jpg");
          if (f.exists()) f.delete();
          if (Net.download(url, f)) Core.fireChange();
        } catch (Throwable t) { }
      }
    }).start();
  }

  public static void publishSettings() {
    try {
      JSONObject p = new JSONObject();
      p.put("start", Core.start());
      p.put("bday", Core.bday());
      p.put("open", Core.open());
      Net.publish("settings", p);
    } catch (Throwable t) { }
  }

  public void onDestroy() {
    alive = false;
    running = false;
    super.onDestroy();
  }
}
