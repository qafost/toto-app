package com.toto.core;

import android.content.Context;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public final class Net {

  public interface Cb { void done(boolean ok, String info); }

  public static void publish(final String type, final JSONObject payload) { publish(type, payload, null); }

  public static void publish(final String type, final JSONObject payload, final Cb cb) {
    new Thread(new Runnable() {
      public void run() {
        boolean ok = false;
        String info = "";
        try {
          JSONObject env = new JSONObject();
          env.put("t", type);
          env.put("id", J.uuid());
          env.put("ts", J.now());
          env.put("from", Core.isHer() ? "her" : "him");
          env.put("p", payload == null ? new JSONObject() : payload);
          ok = post(J.enc(env.toString()));
          if (!ok) info = "send failed";
        } catch (Throwable t) {
          info = String.valueOf(t);
        }
        if (cb != null) cb.done(ok, info);
      }
    }).start();
  }

  static boolean post(String body) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(Cfg.RELAY + "/" + Secret.topic()).openConnection();
      c.setRequestMethod("POST");
      c.setDoOutput(true);
      c.setConnectTimeout(15000);
      c.setReadTimeout(20000);
      c.setRequestProperty("Title", "toto");
      c.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
      byte[] b = body.getBytes("UTF-8");
      OutputStream o = c.getOutputStream();
      o.write(b);
      o.flush();
      o.close();
      int code = c.getResponseCode();
      return code >= 200 && code < 300;
    } catch (Throwable t) {
      return false;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  // Uploads a file to the relay as an attachment and returns its URL, or null.
  public static String upload(File f, String name) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(Cfg.RELAY + "/" + Secret.topic()).openConnection();
      c.setRequestMethod("PUT");
      c.setDoOutput(true);
      c.setConnectTimeout(20000);
      c.setReadTimeout(60000);
      c.setRequestProperty("Filename", name);
      c.setRequestProperty("Content-Type", "application/octet-stream");
      OutputStream o = c.getOutputStream();
      InputStream in = new java.io.FileInputStream(f);
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      in.close();
      o.flush();
      o.close();
      if (c.getResponseCode() < 200 || c.getResponseCode() >= 300) return null;
      String resp = readAll(c.getInputStream());
      JSONObject o2 = new JSONObject(resp);
      JSONObject att = o2.optJSONObject("attachment");
      if (att == null) return null;
      return att.optString("url", null);
    } catch (Throwable t) {
      return null;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  public static boolean download(String url, File dest) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(20000);
      c.setReadTimeout(60000);
      if (c.getResponseCode() != 200) return false;
      File tmp = new File(dest.getAbsolutePath() + ".part");
      FileOutputStream o = new FileOutputStream(tmp);
      InputStream in = c.getInputStream();
      byte[] buf = new byte[16384];
      int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      in.close();
      o.flush();
      o.close();
      return tmp.renameTo(dest);
    } catch (Throwable t) {
      return false;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  public static String readAll(InputStream in) throws Exception {
    BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
    StringBuilder sb = new StringBuilder();
    String line;
    while ((line = r.readLine()) != null) sb.append(line).append('\n');
    r.close();
    return sb.toString();
  }

  public static String fetch(String url) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(15000);
      c.setReadTimeout(20000);
      c.setInstanceFollowRedirects(true);
      if (c.getResponseCode() != 200) return null;
      return readAll(c.getInputStream());
    } catch (Throwable t) {
      return null;
    } finally {
      if (c != null) c.disconnect();
    }
  }
  public static String postJson(String url, String body) {
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(15000);
      c.setReadTimeout(20000);
      c.setRequestMethod("POST");
      c.setDoOutput(true);
      c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      byte[] b = body.getBytes("UTF-8");
      c.setFixedLengthStreamingMode(b.length);
      c.getOutputStream().write(b);
      c.getOutputStream().close();
      int code = c.getResponseCode();
      return code >= 200 && code < 300 ? readAll(c.getInputStream()) : null;
    } catch (Throwable t) {
      return null;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  private Net() {}
}
