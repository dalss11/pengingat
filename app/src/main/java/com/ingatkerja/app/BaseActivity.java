package com.ingatkerja.app;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

/** Dasar semua layar: menerapkan ukuran teks dan tema pilihan di Pengaturan. */
public abstract class BaseActivity extends Activity {
    private int signature;

    private static int signature(Context c) { return Store.theme(c) * 10 + Store.textLevel(c); }

    @Override
    protected void attachBaseContext(Context base) {
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.fontScale = cfg.fontScale * Store.textScale(base);
        int theme = Store.theme(base);
        if (theme == 1) cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        else if (theme == 2) cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
        signature = signature(base);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    @Override
    protected void onResume() {
        super.onResume();
        /* Pengaturan diubah dari layar lain: bangun ulang layar ini agar tampilannya ikut berubah */
        if (signature != signature(this)) recreate();
    }
}
