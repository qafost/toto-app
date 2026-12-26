package com.toto.core;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class Notif {
  public static final String QUIET = "toto_quiet";
  public static final String ALERTS = "toto_alerts";

  public static void channels(Context c) {
    if (Build.VERSION.SDK_INT < 26) return;
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm == null) return;
    NotificationChannel q = new NotificationChannel(QUIET, "توتو معاك", NotificationManager.IMPORTANCE_MIN);
    q.setShowBadge(false);
    q.enableVibration(false);
    nm.createNotificationChannel(q);
    NotificationChannel a = new NotificationChannel(ALERTS, "رسايل وصناديق", NotificationManager.IMPORTANCE_HIGH);
    a.enableVibration(true);
    nm.createNotificationChannel(a);
  }

  public static Notification quiet(Context c, String text, int smallIcon) {
    Notification.Builder b = builder(c, QUIET, smallIcon);
    b.setContentTitle("توتو");
    b.setContentText(text);
    b.setOngoing(true);
    b.setPriority(Notification.PRIORITY_MIN);
    b.setShowWhen(false);
    return b.build();
  }

  public static void show(Context c, int id, String title, String text, int smallIcon) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return;
      channels(c);
      Notification.Builder b = builder(c, ALERTS, smallIcon);
      b.setContentTitle(title);
      b.setContentText(text);
      b.setStyle(new Notification.BigTextStyle().bigText(text));
      b.setAutoCancel(true);
      b.setPriority(Notification.PRIORITY_HIGH);
      nm.notify(id, b.build());
    } catch (Throwable t) { }
  }

  private static Notification.Builder builder(Context c, String channel, int icon) {
    Intent i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
    PendingIntent pi = PendingIntent.getActivity(c, 1, i == null ? new Intent() : i,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(c, channel);
    else b = new Notification.Builder(c);
    b.setSmallIcon(icon);
    b.setContentIntent(pi);
    return b;
  }
  private Notif() {}
}
