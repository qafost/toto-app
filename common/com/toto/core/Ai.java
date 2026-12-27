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
        if (reply == null) reply = local(history);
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
  private static String local(JSONArray history) {
    String last = "";
    try {
      if (history.length() > 0) last = history.getJSONObject(history.length() - 1).optString("content", "");
    } catch (Throwable t) { }
    if (last.contains("فكرني") || last.contains("فكّريني") || last.contains("ذكريني")) return "تحت أمرك. هفكّرك.";
    if (last.contains("ازيك") || last.contains("إزيك") || last.contains("عاملة")) return "أنا كويسة عشان سألتيني. وانتي عاملة إيه؟";
    if (last.contains("بحبك")) return "وأنا بحبك أكتر ♥";
    if (last.contains("صباح")) return "صباح الخير يا توتو. يومك يبقى حلو.";
    if (last.contains("مش قادر") || last.contains("زعلان") || last.contains("تعبان")) return "أنا معاك. خدي نفس عميق ونتكلم براحتك.";
    if (last.contains("؟") || last.contains("?")) return "مش لاقية النت دلوقتي، بس سؤالك وصلني. جرّبي تاني كمان شوية.";
    return "معاك يا توتو. قوليلي أكتر.";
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
