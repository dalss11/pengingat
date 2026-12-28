package com.ingatkerja.app;

import android.content.Context;
import android.content.res.Configuration;

/** Warna, ukuran teks, dan latar widget sesuai Pengaturan (dihitung langsung, tanpa bergantung mode sistem). */
final class WidgetStyle {
    final boolean dark;
    final int fg, muted, accent, danger, bgRes;
    final float scale;

    private WidgetStyle(boolean dark, float scale, int bgRes) {
        this.dark = dark; this.scale = scale; this.bgRes = bgRes;
        fg = dark ? 0xFFEAF4F3 : 0xFF10262B;
        muted = dark ? 0xFFA3BCC0 : 0xFF4A6468;
        accent = dark ? 0xFF4DCAC0 : 0xFF0A7A74;
        danger = dark ? 0xFFFF8A7B : 0xFFC03A28;
    }

    static WidgetStyle of(Context c) {
        int theme = Store.theme(c);
        boolean dark;
        if (theme == 1) dark = false;
        else if (theme == 2) dark = true;
        else dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        int lv = Store.glassLevel(c);
        int[] light = {R.drawable.widget_bg_l0, R.drawable.widget_bg_l1, R.drawable.widget_bg_l2};
        int[] night = {R.drawable.widget_bg_d0, R.drawable.widget_bg_d1, R.drawable.widget_bg_d2};
        return new WidgetStyle(dark, Store.textScale(c), (dark ? night : light)[lv]);
    }
}
