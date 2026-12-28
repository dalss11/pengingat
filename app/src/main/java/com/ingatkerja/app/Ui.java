package com.ingatkerja.app;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.ClipData;
import android.content.ClipboardManager;

/** Pembantu kecil untuk membuat tampilan lewat kode (gaya kaca bening). */
final class Ui {
    private Ui() {}

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Latar gradasi lembut + status bar transparan. Dipanggil di awal tiap layar. */
    @SuppressWarnings("deprecation")
    static void screen(Activity a) {
        a.getWindow().setBackgroundDrawableResource(R.drawable.app_bg);
        a.getWindow().setStatusBarColor(Color.TRANSPARENT);
        a.getWindow().setNavigationBarColor(Color.TRANSPARENT);
        boolean night = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (!night) {
            a.getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    /** Kartu kaca. */
    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundResource(R.drawable.glass_card);
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        return l;
    }

    /** Kartu kaca dengan judul, ditambahkan ke induk. */
    static LinearLayout section(Context c, LinearLayout parent, String title) {
        LinearLayout card = card(c);
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(18);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(c.getColor(R.color.ik_text));
        t.setPadding(0, 0, 0, dp(c, 4));
        card.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(c, 14), 0, 0);
        parent.addView(card, lp);
        return card;
    }

    static TextView label(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(c.getColor(R.color.ik_muted));
        t.setPadding(dp(c, 2), dp(c, 14), 0, dp(c, 4));
        return t;
    }

    static TextView heading(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(20);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(c.getColor(R.color.ik_text));
        t.setPadding(0, dp(c, 20), 0, dp(c, 6));
        return t;
    }

    static TextView body(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(14);
        t.setLineSpacing(0f, 1.15f);
        t.setTextColor(c.getColor(R.color.ik_muted));
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        t.setTextIsSelectable(true);
        return t;
    }

    /** Menyalin teks ke papan klip. */
    static void copy(Context c, String label, String text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(c, "Disalin", Toast.LENGTH_SHORT).show();
    }

    /** Tombol kaca. */
    static Button button(Context c, String text) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setMinHeight(dp(c, 48));
        b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        b.setBackgroundResource(R.drawable.btn_glass);
        b.setTextColor(c.getColor(R.color.ik_text));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        return b;
    }

    /** Tombol utama berwarna gradasi. */
    static Button primary(Context c, String text) {
        Button b = button(c, text);
        b.setBackgroundResource(R.drawable.btn_primary);
        b.setTextColor(Color.WHITE);
        b.setTextSize(16);
        b.setMinHeight(dp(c, 54));
        return b;
    }

    static void input(Context c, EditText e) {
        e.setBackgroundResource(R.drawable.input_bg);
        e.setTextColor(c.getColor(R.color.ik_text));
        e.setHintTextColor(c.getColor(R.color.ik_muted));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    }

    /** Lencana kecil (jumlah tugas, waktu tenggat). */
    static TextView chip(Context c, String text, boolean late) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(12);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(c.getColor(late ? R.color.ik_danger : R.color.ik_accent));
        t.setBackgroundResource(late ? R.drawable.chip_late_bg : R.drawable.chip_bg);
        t.setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 4));
        return t;
    }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    static LinearLayout row(Context c) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }
}
