package com.toto.core;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Talks to our Cloudflare Worker (/chat). No key here: the Worker holds it. */
public final class Ai {
  public interface Cb { void done(String reply, JSONObject card); }

  public static void ask(final JSONArray history, final Cb cb) {
    new Thread(new Runnable() {
      public void run() {
        String reply = null;
        JSONObject card = null;
        try {
          JSONObject body = new JSONObject();
          body.put("messages", history);
          String res = post(Cfg.WORKER + "/chat", body.toString());
          if (res != null) {
            JSONObject o = new JSONObject(res);
            reply = o.optString("reply", "");
            card = o.optJSONObject("card");
            if (reply.length() == 0) reply = null;
          }
        } catch (Throwable t) { }
        if (reply == null) {
          JSONObject[] holder = new JSONObject[1];
          reply = local(history, holder);
          if (card == null) card = holder[0];
        }
        final String r = reply;
        final JSONObject c = card;
        Core.ui(new Runnable() { public void run() { cb.done(r, c); } });
      }
    }).start();
  }

  public static String post(String url, String body) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(url).openConnection();
      c.setRequestMethod("POST");
      c.setConnectTimeout(12000);
      c.setReadTimeout(25000);
      c.setDoOutput(true);
      c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      c.setRequestProperty("X-Toto-Key", Secret.hex(Secret.sha256(Secret.code())));
      byte[] b = body.getBytes("UTF-8");
      OutputStream o = c.getOutputStream();
      o.write(b); o.flush(); o.close();
      int code = c.getResponseCode();
      InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
      if (in == null) return null;
      BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
      StringBuilder sb = new StringBuilder();
      String line;
      while ((line = r.readLine()) != null) sb.append(line);
      r.close();
      if (code < 200 || code >= 300) return null;
      return sb.toString();
    } catch (Throwable t) {
      return null;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  /** works with no network and no key: short, warm, never pretends it did something. */
  private static String local(JSONArray history, JSONObject[] cardOut) {
    String last = "";
    try {
      if (history.length() > 0) last = history.getJSONObject(history.length() - 1).optString("content", "");
    } catch (Throwable t) { }
    String norm = strip(digits(last));
    boolean remind = norm.contains("فكريني") || norm.contains("فكرني") || norm.contains("ذكريني") || norm.contains("فكرنى");
    if (remind) {
      int hour = hour(norm);
      if (hour >= 0) {
        try {
          java.util.Calendar c = java.util.Calendar.getInstance();
          c.set(java.util.Calendar.HOUR_OF_DAY, hour);
          c.set(java.util.Calendar.MINUTE, 0);
          c.set(java.util.Calendar.SECOND, 0);
          if (c.getTimeInMillis() <= System.currentTimeMillis()) c.add(java.util.Calendar.DAY_OF_MONTH, 1);
          String when = J.clock(c.getTimeInMillis());
          String text = norm.replace("فكريني", "").replace("فكرني", "").replace("ذكريني", "").replace("الساعة", "").trim();
          if (text.length() < 3) text = "حاجة مهمة";
          JSONObject card = new JSONObject();
          card.put("label", "تذكير");
          card.put("title", text);
          card.put("detail", when);
          cardOut[0] = card;
          Alarms.remind(Core.ctx(), c.getTimeInMillis(), text, (int) (Math.abs(c.getTimeInMillis() / 60000) % 1000));
          return "تمام، هفكّرك " + when + ".";
        } catch (Throwable t) { }
      }
      return "تحت أمرك. هفكّرك.";
    }
    if (norm.contains("ازيك") || norm.contains("إزيك") || norm.contains("عاملة")) return "أنا كويسة عشان سألتيني. وانتي عاملة إيه؟";
    if (norm.contains("بحبك")) return "وأنا بحبك أكتر ♥";
    if (norm.contains("صباح")) return "صباح الخير يا توتو. يومك يبقى حلو.";
    if (norm.contains("مش قادر") || norm.contains("زعلان") || norm.contains("تعبان")) return "أنا معاك. خدي نفس عميق ونتكلم براحتك.";
    if (norm.contains("؟") || norm.contains("?")) return "مش لاقية النت دلوقتي، بس سؤالك وصلني. جرّبي تاني كمان شوية.";
    return "معاك يا توتو. قوليلي أكتر.";
  }

  /** drops Arabic diacritics so "فكّريني" and "فكريني" match the same word. */
  private static String strip(String s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (ch >= '\u064B' && ch <= '\u0652') continue;
      if (ch == '\u0640') continue;
      b.append(ch);
    }
    return b.toString();
  }

  /** Arabic-Indic digits to Latin, so a time written any way still reads. */
  private static String digits(String s) {
    if (s == null) return "";
    char[] ar = {'\u0660', '\u0661', '\u0662', '\u0663', '\u0664', '\u0665', '\u0666', '\u0667', '\u0668', '\u0669'};
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int k = -1;
      for (int j = 0; j < 10; j++) if (ch == ar[j]) { k = j; break; }
      b.append(k >= 0 ? (char) ('0' + k) : ch);
    }
    return b.toString();
  }

  /** pulls an hour out of "الساعة 4 العصر" / "8 الصبح" / "at 16:30", or -1 */
  private static int hour(String s) {
    int idx = -1;
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) >= '0' && s.charAt(i) <= '9') { idx = i; break; }
    }
    if (idx < 0) return -1;
    int h = 0, j = idx;
    while (j < s.length() && s.charAt(j) >= '0' && s.charAt(j) <= '9' && j - idx < 2) {
      h = h * 10 + (s.charAt(j) - '0');
      j++;
    }
    if (h > 23) return -1;
    boolean pm = s.contains("العصر") || s.contains("بالليل") || s.contains("المسا") || s.contains("الظهر") || s.contains("بعد الضهر");
    boolean am = s.contains("الصبح") || s.contains("الفجر") || s.contains("صباح");
    if (pm && h < 12) h += 12;
    if (am && h == 12) h = 0;
    return h;
  }

  /** uploads a file to the Worker and returns a public URL, or null. */
  public static String upload(java.io.File f, String kind) {
    HttpURLConnection c = null;
    try {
      String name = "story-" + System.currentTimeMillis() + ("video".equals(kind) ? ".mp4" : ".jpg");
      c = (HttpURLConnection) new URL(Cfg.WORKER + "/media?name=" + name).openConnection();
      c.setRequestMethod("POST");
      c.setDoOutput(true);
      c.setConnectTimeout(15000);
      c.setReadTimeout(60000);
      c.setRequestProperty("Content-Type", "video".equals(kind) ? "video/mp4" : "image/jpeg");
      c.setRequestProperty("X-Toto-Key", Secret.hex(Secret.sha256(Secret.code())));
      OutputStream o = c.getOutputStream();
      java.io.FileInputStream in = new java.io.FileInputStream(f);
      byte[] buf = new byte[32768];
      int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      in.close(); o.flush(); o.close();
      int code = c.getResponseCode();
      if (code < 200 || code >= 300) return null;
      BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
      StringBuilder sb = new StringBuilder();
      String line;
      while ((line = r.readLine()) != null) sb.append(line);
      r.close();
      JSONObject o2 = new JSONObject(sb.toString());
      String url = o2.optString("url", "");
      return url.startsWith("https://") ? url : null;
    } catch (Throwable t) {
      return null;
    } finally {
      if (c != null) c.disconnect();
    }
  }
  private Ai() {}
}
