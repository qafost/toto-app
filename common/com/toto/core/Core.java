package com.toto.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;

public final class Core {
  private static Context app;
  private static boolean her = true;
  private static final List<Runnable> listeners = new ArrayList<Runnable>();
  private static Handler main;

  public static void init(Context c, boolean isHer) {
    app = c.getApplicationContext();
    her = isHer;
    if (main == null) main = new Handler(Looper.getMainLooper());
  }

  public static void ui(Runnable r) {
    if (main == null) { r.run(); return; }
    main.post(r);
  }
  public static Context ctx() { return app; }
  public static boolean isHer() { return her; }
  public static SharedPreferences prefs() { return app.getSharedPreferences("toto", Context.MODE_PRIVATE); }

  public static String start() { return prefs().getString("start", "2021-08-16"); }
  public static String bday() { return prefs().getString("bday", "2009-09-09"); }
  public static String open() { return prefs().getString("open", "07:00"); }
  public static void set(String k, String v) { prefs().edit().putString(k, v).apply(); }
  public static String get(String k, String d) { return prefs().getString(k, d); }

  public static int hearts() { return prefs().getInt("hearts", 0); }
  public static void setHearts(int n) { prefs().edit().putInt("hearts", n).apply(); }
  public static void addHeart(int n) { setHearts(Math.max(0, hearts() + n)); }

  public static void onChange(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
  public static void offChange(Runnable r) { listeners.remove(r); }
  public static void fireChange() {
    final List<Runnable> copy = new ArrayList<Runnable>(listeners);
    ui(new Runnable() {
      public void run() {
        for (int i = 0; i < copy.size(); i++) { try { copy.get(i).run(); } catch (Throwable t) { } }
      }
    });
  }
  private Core() {}
}
