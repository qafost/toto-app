package com.toto.admin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.toto.core.*;

public class Lock extends Activity {
  private EditText code;
  private TextView[] digits = new TextView[4];
  private View[] cells = new View[4];

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { boot(); } catch (Throwable t) { setContentView(U.crashView(this, t)); }
  }

  private int dp(float v) { return U.dp(this, v); }

  private void boot() {
    Core.init(getApplicationContext(), false);
    try { getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL); } catch (Throwable t) { }
    if (Core.get("code", "").length() == 0) Core.set("code", "2021");

    FrameLayout frame = new FrameLayout(this);
    frame.addView(new Px.Wash(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    Px.Abs a = new Px.Abs(this, 752f);
    a.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

    View chip = new View(this);
    chip.setBackground(new Px.CardBg(0xEBF8F4FF, 0, 33.35f, 0f, 0f, 0f, 0f));
    a.put(chip, 146.7f, 251.2f, 66.7f, 66.7f);
    a.put(U.icon(this, R.drawable.px_ic_lock, 0xFF6A47EE, 28f), 166.1f, 270.6f, 28f, 28f);

    TextView eb = Px.text(this, "لوحة التحكم", 11f, 0xFF8D86A7, Px.alex(this, 500), Gravity.CENTER);
    a.put(eb, 100f, 329.2f, 160f, 13f);
    TextView tt = Px.text(this, "توتو", 40f, 0xFF161132, Px.uth(this), Gravity.CENTER);
    a.put(tt, 100f, 342.2f, 160f, 59.2f);
    TextView body = Px.text(this, "ادخل الكود السري عشان تفتح لوحة التحكم", 11f, 0xFF5A5377, Px.alex(this, 400), Gravity.CENTER);
    body.setMaxLines(1);
    a.put(body, 50f, 406.8f, 260f, 18.7f);

    float cx = 88f;
    for (int i = 0; i < 4; i++) {
      View c = new View(this);
      cells[i] = c;
      a.put(c, cx + i * 48f, 440.8f, 40f, 50f);
      TextView d = Px.text(this, "", 23.3f, 0xFF161132, Px.uth(this), Gravity.CENTER);
      a.put(d, cx + i * 48f, 440.8f, 40f, 50f);
      digits[i] = d;
    }
    paintCells(0);

    code = new EditText(this);
    code.setInputType(InputType.TYPE_CLASS_NUMBER);
    code.setTextColor(Color.TRANSPARENT);
    code.setBackground(null);
    code.setCursorVisible(false);
    code.setGravity(Gravity.CENTER);
    code.setPadding(0, 0, 0, 0);
    code.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a1, int a2, int a3) { }
      public void onTextChanged(CharSequence s, int a1, int a2, int a3) { }
      public void afterTextChanged(Editable e) {
        String v = e.toString();
        for (int i = 0; i < 4; i++) digits[i].setText(i < v.length() ? String.valueOf(v.charAt(i)) : "");
        paintCells(v.length());
        if (v.length() == 4) tryCode();
      }
    });
    a.put(code, 88f, 440.8f, 184f, 50f);

    View btn = new View(this);
    btn.setBackground(new Px.CardBg(0xEBEFE9FF, 0, 8.7f, 0f, 0f, 0f, 0f));
    btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tryCode(); } });
    a.put(btn, 86.7f, 508.1f, 186.7f, 32f);
    a.put(Px.text(this, "دخول", 11.3f, 0xFF3E21B8, Px.alex(this, 700), Gravity.CENTER), 86.7f, 508.1f, 186.7f, 32f);

    a.put(Px.text(this, "محمي بكود · 4 أرقام", 9.7f, 0xFF8C86A7, Px.alex(this, 400), Gravity.CENTER), 100f, 548.8f, 160f, 11.3f);

    frame.addView(a, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    setContentView(frame);
    code.requestFocus();
  }

  private void paintCells(int focused) {
    for (int i = 0; i < 4; i++) {
      boolean on = i == focused;
      cells[i].setBackground(new Px.CardBg(on ? 0xFFFFFFFF : 0xB8FFFFFF, on ? 0xFF7C5CFF : 0xFFE9E1FA, 8.7f, 0f, 0f, 0f, 0f));
    }
  }

  private void tryCode() {
    String c = code.getText().toString().trim();
    if (c.equals(Core.get("code", "2021"))) {
      startActivity(new Intent(this, Admin.class));
      finish();
    } else {
      Toast.makeText(this, "الكود غلط", Toast.LENGTH_SHORT).show();
      code.setText("");
    }
  }
}
