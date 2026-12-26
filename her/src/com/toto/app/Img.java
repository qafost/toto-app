package com.toto.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

public final class Img {
  public static void load(ImageView v, String path, int maxPx) {
    try {
      if (path == null || path.length() == 0) return;
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(path, o);
      int s = 1;
      while (o.outWidth / s > maxPx) s *= 2;
      BitmapFactory.Options o2 = new BitmapFactory.Options();
      o2.inSampleSize = s;
      Bitmap b = BitmapFactory.decodeFile(path, o2);
      if (b != null) v.setImageBitmap(b);
    } catch (Throwable t) { }
  }
  private Img() {}
}
