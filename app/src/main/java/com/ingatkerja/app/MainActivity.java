package com.ingatkerja.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Layar utama: daftar semua tugas, sama seperti widget tetapi lebih lengkap. */
public class MainActivity extends Activity {
    private LinearLayout banners, content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Ingat Kerja");
        int pad = Ui.dp(this, 16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, 0);

        LinearLayout top = Ui.row(this);
        TextView name = new TextView(this);
        name.setText("Ingat Kerja");
        name.setTextSize(26);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        top.addView(name, Ui.weight(1));
        Button settings = Ui.button(this, "Pengaturan");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        top.addView(settings);
        root.addView(top);

        banners = new LinearLayout(this);
        banners.setOrientation(LinearLayout.VERTICAL);
        root.addView(banners);

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        Button add = Ui.button(this, "+  Tambah tugas");
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, EditActivity.class)); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 12));
        root.addView(add, lp);

        setContentView(root);
        Notifier.ensureChannels(this);
        /* hanya sekali saat layar dibuat; di onResume akan berulang tanpa henti bila izin sudah ditolak */
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Scheduler.process(this, true);
        renderBanners();
        renderList();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        renderBanners();
    }

    private void addBanner(String text, String buttonText, View.OnClickListener action) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        box.setPadding(p, p, p, p);
        box.setBackgroundResource(R.drawable.banner_bg);
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        box.addView(t);
        Button b = Ui.button(this, buttonText);
        b.setOnClickListener(action);
        box.addView(b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, Ui.dp(this, 10), 0, 0);
        banners.addView(box, lp);
    }

    private void renderBanners() {
        banners.removeAllViews();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null && !nm.areNotificationsEnabled()) {
            addBanner("Notifikasi mati, jadi pengingat tidak akan muncul.", "Aktifkan notifikasi", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
                    } else {
                        openNotificationSettings();
                    }
                }
            });
        }
        if (!Scheduler.canExact(this)) {
            addBanner("Izin alarm tepat waktu belum diberikan, pengingat bisa telat beberapa menit.", "Beri izin alarm", new View.OnClickListener() {
                @Override public void onClick(View v) { openExactAlarmSettings(); }
            });
        }
        PowerManager pm = getSystemService(PowerManager.class);
        if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName()) && !Store.batteryBannerDismissed(this)) {
            addBanner("Agar pengingat tidak telat, jangan batasi baterai untuk aplikasi ini.", "Lihat panduan", new View.OnClickListener() {
                @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
            });
        }
    }

    private void openNotificationSettings() {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        try { startActivity(i); } catch (Exception e) { openAppInfo(); }
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                return;
            } catch (Exception ignored) { /* jatuh ke info aplikasi */ }
        }
        openAppInfo();
    }

    private void openAppInfo() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
            Toast.makeText(this, "Buka Pengaturan HP, lalu Aplikasi, lalu Ingat Kerja.", Toast.LENGTH_LONG).show();
        }
    }

    private void renderList() {
        content.removeAllViews();
        long now = System.currentTimeMillis();
        List<Logic.Group> groups = Logic.groupTasks(Store.load(this), now);
        if (groups.isEmpty()) {
            TextView empty = Ui.body(this, "Belum ada tugas. Ketuk \"Tambah tugas\" di bawah, atau tombol + di widget.");
            empty.setPadding(0, Ui.dp(this, 24), 0, 0);
            content.addView(empty);
            return;
        }
        for (Logic.Group g : groups) {
            TextView h = new TextView(this);
            h.setText(g.label.toUpperCase() + "  " + g.items.size());
            h.setTextSize(12);
            h.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            h.setLetterSpacing(0.07f);
            h.setTextColor(getColor("terlambat".equals(g.key) ? R.color.ik_danger : R.color.ik_muted));
            h.setPadding(Ui.dp(this, 4), Ui.dp(this, 18), 0, Ui.dp(this, 4));
            content.addView(h);
            for (final Logic.Task t : g.items) content.addView(taskRow(t, now));
        }
    }

    private View taskRow(final Logic.Task t, long now) {
        boolean overdue = t.due < now;
        LinearLayout row = Ui.row(this);
        row.setMinimumHeight(Ui.dp(this, 52));

        CheckBox cb = new CheckBox(this);
        cb.setContentDescription("Tandai selesai: " + t.title);
        cb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Repo.complete(MainActivity.this, t.id);
                Toast.makeText(MainActivity.this, "Selesai: " + t.title, Toast.LENGTH_SHORT).show();
                renderList();
            }
        });
        row.addView(cb);

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        String label = t.title;
        if (!Logic.REPEAT_NONE.equals(t.repeat)) label += "  \u21BB";
        if (Logic.REMIND_LOUD.equals(t.remind)) label += "  \uD83D\uDD14";
        title.setText(label);
        title.setTextSize(16);
        TextView when = new TextView(this);
        when.setText(Logic.relativeTime(t.due, now));
        when.setTextSize(13);
        when.setTextColor(getColor(overdue ? R.color.ik_danger : R.color.ik_muted));
        text.addView(title);
        text.addView(when);
        text.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text, Ui.weight(1));

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, EditActivity.class);
                i.putExtra(WidgetProvider.EXTRA_ID, t.id);
                startActivity(i);
            }
        });
        return row;
    }
}
