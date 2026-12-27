package com.toto.core;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class Boot extends BroadcastReceiver {
  public void onReceive(Context c, Intent intent) {
    try {
      String a = intent == null ? "" : intent.getAction();
      Sync.start(c);
      Alarms.schedule(c);
      if (Alarms.ACTION.equals(a)) tick(c);
      if (Alarms.REMIND.equals(a)) {
        String text = intent.getStringExtra("text");
        int id = intent.getIntExtra("id", 1);
        if (text != null && text.length() > 0) Notif.show(c, 500 + id, "توتو", text, android.R.drawable.ic_dialog_info);
      }
    } catch (Throwable t) { }
  }

  private void tick(Context c) {
    try {
      if (!Core.isHer()) return;
      String today = J.today();
      Store.Box b = Store.get(c).boxFor(today);
      boolean unlocked = b != null && J.parseTime(b.openAt).getTimeInMillis() <= J.now();
      if (unlocked && b.openedAt == 0) {
        Notif.show(c, 201, "صندوق النهاردة", "الصندوق فتح ♥", android.R.drawable.ic_dialog_info);
      }
      String bday = Core.bday();
      if (bday != null && bday.length() >= 5 && today.length() >= 5 && bday.substring(4).equals(today.substring(4))) {
        Notif.show(c, 202, "كل سنة وأنتي طيبة", "عيد ميلادك النهاردة", android.R.drawable.ic_dialog_info);
      }
    } catch (Throwable t) { }
  }
}
