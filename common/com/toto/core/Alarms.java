package com.toto.core;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;

public final class Alarms {
  public static final String ACTION = "com.toto.TICK";

  public static void schedule(Context c) {
    try {
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      if (am == null) return;
      Calendar next = J.parseTime(Core.open());
      if (next.getTimeInMillis() <= J.now()) next.add(Calendar.DAY_OF_MONTH, 1);
      Intent i = new Intent(c, Boot.class);
      i.setAction(ACTION);
      PendingIntent pi = PendingIntent.getBroadcast(c, 9, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      try {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
      } catch (Throwable t) {
        am.set(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
      }
    } catch (Throwable t) { }
  }
  private Alarms() {}
}
