package com.toto.core;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONObject;

public final class Update {
  public interface Cb { void done(boolean newer, int version, String url); }

  public static void check(final Context c, final Cb cb) {
    new Thread(new Runnable() {
      public void run() {
        boolean newer = false;
        int ver = U.appCode(c);
        String url = "";
        try {
          String body = Net.fetch(Cfg.UPDATE_JSON);
          if (body == null || body.indexOf("version") < 0) body = Net.fetch(Cfg.UPDATE_JSON_FALLBACK);
          if (body != null) {
            JSONObject o = new JSONObject(body);
            String p = Core.isHer() ? "her_" : "admin_";
            ver = o.optInt(p + "version", U.appCode(c));
            url = o.optString(p + "url", "");
            newer = ver > U.appCode(c) && url.startsWith("https://");
          }
        } catch (Throwable t) { }
        if (cb != null) cb.done(newer, ver, url);
      }
    }).start();
  }

  public static void open(Context c, String url) {
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
    } catch (Throwable t) { }
  }
  private Update() {}
}
