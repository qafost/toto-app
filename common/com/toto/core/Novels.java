package com.toto.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Typeface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** الروايات: الغلاف والصفحات ومكان القراءة والطلبات. */
public final class Novels {
  public static class Page {
    public String kind = "text", body = "", image = "", caption = "", chapter = "";
  }
  public static class Novel {
    public String id = "", title = "", author = "", cover = "", asset = "";
    public int c1 = 0xFF8B67FF, c2 = 0xFF5B3FE0;
    public boolean published = true;
    public long ts = 0;
    public List<Page> pages = new ArrayList<Page>();
    public int chapters() {
      int n = 0; String last = null;
      for (Page p : pages) { if (p.chapter != null && p.chapter.length() > 0 && !p.chapter.equals(last)) { n++; last = p.chapter; } }
      return Math.max(1, n);
    }
  }

  private static DB db;
  public static DB get(Context c) { if (db == null) db = new DB(c.getApplicationContext()); return db; }

  public static class DB extends SQLiteOpenHelper {
    public DB(Context c) { super(c, "novels.db", null, 1); }
    public void onCreate(SQLiteDatabase d) {
      d.execSQL("CREATE TABLE n(id TEXT PRIMARY KEY,title TEXT,author TEXT,cover TEXT,asset TEXT,c1 INTEGER,c2 INTEGER,pub INTEGER,ts INTEGER)");
      d.execSQL("CREATE TABLE p(nid TEXT,i INTEGER,kind TEXT,body TEXT,img TEXT,cap TEXT,ch TEXT)");
      d.execSQL("CREATE TABLE g(nid TEXT PRIMARY KEY,page INTEGER,started INTEGER,updated INTEGER)");
      d.execSQL("CREATE TABLE q(id TEXT PRIMARY KEY,nid TEXT,at INTEGER)");
    }
    public void onUpgrade(SQLiteDatabase d, int a, int b) { }
  }

  public static List<Novel> all(Context c, boolean onlyPublished) {
    List<Novel> out = new ArrayList<Novel>();
    try {
      Cursor k = get(c).getReadableDatabase().rawQuery(
          "SELECT id,title,author,cover,asset,c1,c2,pub,ts FROM n" + (onlyPublished ? " WHERE pub=1" : "") + " ORDER BY ts DESC", null);
      while (k.moveToNext()) {
        Novel n = new Novel();
        n.id = k.getString(0); n.title = k.getString(1); n.author = k.getString(2);
        n.cover = k.getString(3); n.asset = k.getString(4);
        n.c1 = k.getInt(5); n.c2 = k.getInt(6); n.published = k.getInt(7) == 1; n.ts = k.getLong(8);
        out.add(n);
      }
      k.close();
    } catch (Throwable t) { }
    return out;
  }

  public static Novel get(Context c, String id) {
    for (Novel n : all(c, false)) if (n.id.equals(id)) { n.pages = pages(c, id); return n; }
    return null;
  }

  public static List<Page> pages(Context c, String id) {
    List<Page> out = new ArrayList<Page>();
    try {
      Cursor k = get(c).getReadableDatabase().rawQuery("SELECT kind,body,img,cap,ch FROM p WHERE nid=? ORDER BY i", new String[]{id});
      while (k.moveToNext()) {
        Page p = new Page();
        p.kind = k.getString(0); p.body = k.getString(1); p.image = k.getString(2);
        p.caption = k.getString(3); p.chapter = k.getString(4);
        out.add(p);
      }
      k.close();
    } catch (Throwable t) { }
    return out;
  }

  public static void save(Context c, Novel n) {
    try {
      SQLiteDatabase d = get(c).getWritableDatabase();
      ContentValues v = new ContentValues();
      v.put("id", n.id); v.put("title", n.title); v.put("author", n.author);
      v.put("cover", n.cover); v.put("asset", n.asset);
      v.put("c1", n.c1); v.put("c2", n.c2); v.put("pub", n.published ? 1 : 0);
      v.put("ts", n.ts == 0 ? System.currentTimeMillis() : n.ts);
      d.insertWithOnConflict("n", null, v, SQLiteDatabase.CONFLICT_REPLACE);
      d.delete("p", "nid=?", new String[]{n.id});
      for (int i = 0; i < n.pages.size(); i++) {
        Page p = n.pages.get(i);
        ContentValues w = new ContentValues();
        w.put("nid", n.id); w.put("i", i); w.put("kind", p.kind); w.put("body", p.body);
        w.put("img", p.image); w.put("cap", p.caption); w.put("ch", p.chapter);
        d.insert("p", null, w);
      }
    } catch (Throwable t) { }
  }

  public static void remove(Context c, String id) {
    try {
      SQLiteDatabase d = get(c).getWritableDatabase();
      d.delete("n", "id=?", new String[]{id});
      d.delete("p", "nid=?", new String[]{id});
      d.delete("g", "nid=?", new String[]{id});
    } catch (Throwable t) { }
  }

  public static int page(Context c, String id) {
    try {
      Cursor k = get(c).getReadableDatabase().rawQuery("SELECT page FROM g WHERE nid=?", new String[]{id});
      int p = 0; if (k.moveToNext()) p = k.getInt(0); k.close(); return p;
    } catch (Throwable t) { return 0; }
  }

  public static int days(Context c, String id) {
    try {
      Cursor k = get(c).getReadableDatabase().rawQuery("SELECT started FROM g WHERE nid=?", new String[]{id});
      long s = 0; if (k.moveToNext()) s = k.getLong(0); k.close();
      if (s == 0) return 1;
      long d = (System.currentTimeMillis() - s) / 86400000L;
      return (int) Math.max(1, d + 1);
    } catch (Throwable t) { return 1; }
  }

  public static void setPage(Context c, String id, int page) {
    try {
      SQLiteDatabase d = get(c).getWritableDatabase();
      Cursor k = d.rawQuery("SELECT started FROM g WHERE nid=?", new String[]{id});
      long started = System.currentTimeMillis();
      if (k.moveToNext()) { long s = k.getLong(0); if (s > 0) started = s; }
      k.close();
      ContentValues v = new ContentValues();
      v.put("nid", id); v.put("page", page); v.put("started", started); v.put("updated", System.currentTimeMillis());
      d.insertWithOnConflict("g", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    } catch (Throwable t) { }
  }

  /** «ابعث لي روايات جديدة» — بتتحفظ محليًا وتتبعت للأدمن. */
  public static void request(final Context c, final String novelId) {
    try {
      SQLiteDatabase d = get(c).getWritableDatabase();
      ContentValues v = new ContentValues();
      v.put("id", novelId + "-" + System.currentTimeMillis());
      v.put("nid", novelId);
      v.put("at", System.currentTimeMillis());
      d.insert("q", null, v);
    } catch (Throwable t) { }
    new Thread(new Runnable() {
      public void run() {
        try {
          JSONObject o = new JSONObject();
          o.put("novel", novelId);
          o.put("at", System.currentTimeMillis());
          Net.postJson(Cfg.WORKER + "/requests", o.toString());
        } catch (Throwable t) { }
      }
    }).start();
  }

  public static int pending(Context c) {
    try {
      Cursor k = get(c).getReadableDatabase().rawQuery("SELECT count(*) FROM q", null);
      int n = 0; if (k.moveToNext()) n = k.getInt(0); k.close(); return n;
    } catch (Throwable t) { return 0; }
  }

  /** يجيب الروايات من الـWorker ويحدّث المحلي. */
  public static void sync(final Context c, final Runnable done) {
    new Thread(new Runnable() {
      public void run() {
        try {
          String s = Net.fetch(Cfg.WORKER + "/novels");
          JSONObject o = new JSONObject(s);
          JSONArray a = o.optJSONArray("novels");
          if (a != null) {
            for (int i = 0; i < a.length(); i++) {
              JSONObject j = a.getJSONObject(i);
              Novel n = new Novel();
              n.id = j.optString("id"); n.title = j.optString("title"); n.author = j.optString("author");
              n.cover = j.optString("cover"); n.asset = j.optString("asset");
              n.c1 = j.optInt("c1", 0xFF8B67FF); n.c2 = j.optInt("c2", 0xFF5B3FE0);
              n.published = j.optBoolean("published", true);
              n.ts = j.optLong("ts", 0);
              JSONArray ps = j.optJSONArray("pages");
              if (ps != null) {
                for (int k = 0; k < ps.length(); k++) {
                  JSONObject q = ps.getJSONObject(k);
                  Page p = new Page();
                  p.kind = q.optString("kind", "text"); p.body = q.optString("body");
                  p.image = q.optString("image"); p.caption = q.optString("caption");
                  p.chapter = q.optString("chapter");
                  n.pages.add(p);
                }
              }
              save(c, n);
            }
          }
        } catch (Throwable t) { }
        if (done != null) done.run();
      }
    }).start();
  }

  /** الخط الأدبي: نسخ عربي، للقراءة وعناوين الأغلفة بس. */
  public static Typeface naskh(Context c) {
    try { return Typeface.createFromAsset(c.getAssets(), "fonts/naskh.ttf"); }
    catch (Throwable t) { return Kit.font(c, 400); }
  }

  private Novels() {}
}
