package com.toto.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class Store extends SQLiteOpenHelper {
  public static class Box {
    public String id = "", date = "", kind = "text", body = "", media = "", mediaPath = "", openAt = "07:00";
    public long ts = 0, openedAt = 0;
  }
  public static class Mem {
    public String id = "", url = "", path = "", caption = "", date = "";
    public long ts = 0;
  }
  public static class Note {
    public String id = "", body = "";
    public long ts = 0;
  }

  private static Store inst;

  public static synchronized Store get(Context c) {
    if (inst == null) inst = new Store(c.getApplicationContext());
    return inst;
  }

  private Store(Context c) { super(c, "toto.db", null, 1); }

  public void onCreate(SQLiteDatabase db) {
    db.execSQL("CREATE TABLE boxes(id TEXT PRIMARY KEY, date TEXT, kind TEXT, body TEXT, media TEXT, mediaPath TEXT, openAt TEXT, openedAt INTEGER, ts INTEGER)");
    db.execSQL("CREATE TABLE mems(id TEXT PRIMARY KEY, url TEXT, path TEXT, caption TEXT, date TEXT, ts INTEGER)");
    db.execSQL("CREATE TABLE notes(id TEXT PRIMARY KEY, body TEXT, ts INTEGER)");
    db.execSQL("CREATE INDEX ix_boxes_date ON boxes(date)");
  }

  public void onUpgrade(SQLiteDatabase db, int a, int b) { }

  public void saveBox(Box b) {
    ContentValues v = new ContentValues();
    v.put("id", b.id); v.put("date", b.date); v.put("kind", b.kind); v.put("body", b.body);
    v.put("media", b.media); v.put("mediaPath", b.mediaPath); v.put("openAt", b.openAt);
    v.put("openedAt", b.openedAt); v.put("ts", b.ts);
    getWritableDatabase().insertWithOnConflict("boxes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
  }

  public Box boxFor(String date) {
    Cursor c = getReadableDatabase().rawQuery("SELECT id,date,kind,body,media,mediaPath,openAt,openedAt,ts FROM boxes WHERE date=? ORDER BY ts DESC LIMIT 1", new String[]{date});
    Box b = null;
    if (c.moveToFirst()) b = readBox(c);
    c.close();
    return b;
  }

  public Box boxById(String id) {
    Cursor c = getReadableDatabase().rawQuery("SELECT id,date,kind,body,media,mediaPath,openAt,openedAt,ts FROM boxes WHERE id=?", new String[]{id});
    Box b = null;
    if (c.moveToFirst()) b = readBox(c);
    c.close();
    return b;
  }

  public List<Box> upcoming(String fromDate) {
    List<Box> out = new ArrayList<Box>();
    Cursor c = getReadableDatabase().rawQuery("SELECT id,date,kind,body,media,mediaPath,openAt,openedAt,ts FROM boxes WHERE date>=? ORDER BY date ASC", new String[]{fromDate});
    while (c.moveToNext()) out.add(readBox(c));
    c.close();
    return out;
  }

  private Box readBox(Cursor c) {
    Box b = new Box();
    b.id = c.getString(0); b.date = c.getString(1); b.kind = c.getString(2); b.body = c.getString(3);
    b.media = c.getString(4); b.mediaPath = c.getString(5); b.openAt = c.getString(6);
    b.openedAt = c.getLong(7); b.ts = c.getLong(8);
    return b;
  }

  public void markOpened(String id, long when) {
    ContentValues v = new ContentValues();
    v.put("openedAt", when);
    getWritableDatabase().update("boxes", v, "id=?", new String[]{id});
  }

  public void setMediaPath(String id, String path) {
    ContentValues v = new ContentValues();
    v.put("mediaPath", path);
    getWritableDatabase().update("boxes", v, "id=?", new String[]{id});
  }

  public void deleteBox(String id) {
    getWritableDatabase().delete("boxes", "id=?", new String[]{id});
  }

  public void addMem(Mem m) {
    ContentValues v = new ContentValues();
    v.put("id", m.id); v.put("url", m.url); v.put("path", m.path);
    v.put("caption", m.caption); v.put("date", m.date); v.put("ts", m.ts);
    getWritableDatabase().insertWithOnConflict("mems", null, v, SQLiteDatabase.CONFLICT_REPLACE);
  }

  public void setMemPath(String id, String path) {
    ContentValues v = new ContentValues();
    v.put("path", path);
    getWritableDatabase().update("mems", v, "id=?", new String[]{id});
  }

  public List<Mem> mems() {
    List<Mem> out = new ArrayList<Mem>();
    Cursor c = getReadableDatabase().rawQuery("SELECT id,url,path,caption,date,ts FROM mems ORDER BY ts DESC", null);
    while (c.moveToNext()) {
      Mem m = new Mem();
      m.id = c.getString(0); m.url = c.getString(1); m.path = c.getString(2);
      m.caption = c.getString(3); m.date = c.getString(4); m.ts = c.getLong(5);
      out.add(m);
    }
    c.close();
    return out;
  }

  public int memCount() {
    Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM mems", null);
    int n = 0;
    if (c.moveToFirst()) n = c.getInt(0);
    c.close();
    return n;
  }

  public void addNote(Note n) {
    ContentValues v = new ContentValues();
    v.put("id", n.id); v.put("body", n.body); v.put("ts", n.ts);
    getWritableDatabase().insertWithOnConflict("notes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
  }

  public List<Note> notes() {
    List<Note> out = new ArrayList<Note>();
    Cursor c = getReadableDatabase().rawQuery("SELECT id,body,ts FROM notes ORDER BY ts DESC LIMIT 60", null);
    while (c.moveToNext()) {
      Note n = new Note();
      n.id = c.getString(0); n.body = c.getString(1); n.ts = c.getLong(2);
      out.add(n);
    }
    c.close();
    return out;
  }
}
