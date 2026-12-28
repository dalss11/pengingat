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
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Layar utama: daftar semua tugas, sama seperti widget tetapi lebih lengkap. */
public class MainActivity extends BaseActivity {
    private LinearLayout banners, content, duckRow;
    private ImageView duckView;
    private TextView duckText, dateText;
    private LinearLayout chipsRow;
    private ObjectAnimator idle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Ingat Kerja");
        int pad = Ui.dp(this, 16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, 0);

        Ui.screen(this);
        LinearLayout top = Ui.row(this);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText("Ingat Kerja");
        name.setTextSize(30);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(getColor(R.color.ik_text));
        dateText = new TextView(this);
        dateText.setTextSize(14);
        dateText.setTextColor(getColor(R.color.ik_muted));
        titles.addView(name);
        titles.addView(dateText);
        top.addView(titles, Ui.weight(1));
        Button settings = Ui.button(this, "Pengaturan");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        top.addView(settings);
        root.addView(top);

        duckRow = Ui.card(this);
        duckRow.setBackgroundResource(R.drawable.hero_card);
        duckRow.setOrientation(LinearLayout.HORIZONTAL);
        duckRow.setGravity(Gravity.CENTER_VERTICAL);
        duckView = new ImageView(this);
        duckView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        duckRow.addView(duckView, new LinearLayout.LayoutParams(Ui.dp(this, 92), Ui.dp(this, 92)));
        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        heroText.setPadding(Ui.dp(this, 12), 0, 0, 0);
        duckText = new TextView(this);
        duckText.setTextSize(17);
        duckText.setTypeface(Typeface.DEFAULT_BOLD);
        duckText.setTextColor(getColor(R.color.ik_text));
        heroText.addView(duckText);
        chipsRow = Ui.row(this);
        chipsRow.setPadding(0, Ui.dp(this, 8), 0, 0);
        heroText.addView(chipsRow);
        duckRow.addView(heroText, Ui.weight(1));
        duckRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { jump(); }
        });
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(-1, -2);
        heroLp.setMargins(0, Ui.dp(this, 14), 0, 0);
        root.addView(duckRow, heroLp);

        banners = new LinearLayout(this);
        banners.setOrientation(LinearLayout.VERTICAL);
        root.addView(banners);

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        Button copyAll = Ui.button(this, "Salin semua tugas");
        copyAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.copy(MainActivity.this, "Daftar tugas", Export.list(Store.load(MainActivity.this), System.currentTimeMillis()));
            }
        });
        root.addView(copyAll, new LinearLayout.LayoutParams(-1, -2));
        Button add = Ui.primary(this, "+  Tambah tugas");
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
        dateText.setText(todayLabel());
        renderBanners();
        renderList(true);
        renderDuck();
    }

    private static final String[] HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
    private static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
            "Agustus", "September", "Oktober", "November", "Desember"};

    private static String todayLabel() {
        java.time.LocalDate d = java.time.LocalDate.now();
        return HARI[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + " " + BULAN[d.getMonthValue() - 1];
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (idle != null) { idle.cancel(); idle = null; }
    }

    /** Bebek di layar aplikasi: bergoyang pelan selama layar terbuka saja (berhenti saat ditutup). */
    private void renderDuck() {
        long now = System.currentTimeMillis();
        List<Logic.Task> tasks = Store.load(this);
        Duck.State st = Duck.pick(tasks, now, Store.duckTimes(this));
        Logic.Summary sum = Logic.summary(tasks, now);
        duckView.setVisibility(Store.duckOn(this) ? View.VISIBLE : View.GONE);
        duckView.setImageResource(WidgetProvider.duckRes(st.pose));
        duckText.setVisibility(Store.phraseOn(this) ? View.VISIBLE : View.GONE);
        duckText.setText(st.phrase);
        chipsRow.removeAllViews();
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.setMargins(0, 0, Ui.dp(this, 6), 0);
        chipsRow.addView(Ui.chip(this, sum.active + " tugas", false), cl);
        if (sum.overdue > 0) chipsRow.addView(Ui.chip(this, sum.overdue + " terlambat", true), cl);
        if (idle != null) idle.cancel();
        if (Store.duckOn(this)) {
            idle = ObjectAnimator.ofFloat(duckView, "translationY", 0f, -Ui.dp(this, 5));
            idle.setDuration(900);
            idle.setRepeatMode(ValueAnimator.REVERSE);
            idle.setRepeatCount(ValueAnimator.INFINITE);
            idle.setInterpolator(new AccelerateDecelerateInterpolator());
            idle.start();
        }
    }

    /** Ketuk bebek: melompat sambil tepuk sayap. */
    private void jump() {
        if (!Store.duckOn(this)) return;
        duckView.setImageResource(WidgetProvider.duckRes(Duck.FLAP1));
        duckView.animate().cancel();
        duckView.animate().translationY(-Ui.dp(this, 22)).rotation(8f).setDuration(180)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        duckView.setImageResource(WidgetProvider.duckRes(Duck.FLAP2));
                        duckView.animate().translationY(0f).rotation(0f).setDuration(220)
                                .withEndAction(new Runnable() {
                                    @Override public void run() { renderDuck(); }
                                }).start();
                    }
                }).start();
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

    private void appear(View v, int i, boolean anim) {
        if (!anim) return;
        v.setAlpha(0f);
        v.setTranslationY(Ui.dp(this, 18));
        v.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(i, 6) * 70L).setDuration(320).start();
    }

    private void renderList(boolean anim) {
        content.removeAllViews();
        long now = System.currentTimeMillis();
        List<Logic.Group> groups = Logic.groupTasks(Store.load(this), now);
        if (groups.isEmpty()) {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.body(this, "Belum ada tugas. Ketuk \"Tambah tugas\" di bawah, atau tombol + di widget."));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, Ui.dp(this, 16), 0, 0);
            content.addView(card, lp);
            appear(card, 0, anim);
            return;
        }
        int idx = 0;
        for (Logic.Group g : groups) {
            TextView h = new TextView(this);
            h.setText(g.label.toUpperCase() + "  " + g.items.size());
            h.setTextSize(12);
            h.setTypeface(Typeface.DEFAULT_BOLD);
            h.setLetterSpacing(0.07f);
            h.setTextColor(getColor("terlambat".equals(g.key) ? R.color.ik_danger : R.color.ik_muted));
            h.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 6));
            content.addView(h);
            LinearLayout card = Ui.card(this);
            card.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            boolean first = true;
            for (final Logic.Task t : g.items) {
                if (!first) {
                    View line = new View(this);
                    line.setBackgroundColor(getColor(R.color.ik_line));
                    LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, 1);
                    ll.setMargins(Ui.dp(this, 48), 0, Ui.dp(this, 8), 0);
                    card.addView(line, ll);
                }
                first = false;
                card.addView(taskRow(t, now));
            }
            content.addView(card);
            appear(card, idx++, anim);
        }
        View space = new View(this);
        content.addView(space, new LinearLayout.LayoutParams(-1, Ui.dp(this, 12)));
    }

    private void copyMenu(final Logic.Task t) {
        final long now = System.currentTimeMillis();
        new android.app.AlertDialog.Builder(this)
                .setTitle(t.title)
                .setItems(new String[]{"Salin judul", "Salin lengkap (tenggat, catatan)", "Ubah tugas"},
                        new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                if (which == 0) Ui.copy(MainActivity.this, "Tugas", Export.titleOnly(t));
                                else if (which == 1) Ui.copy(MainActivity.this, "Tugas", Export.full(t, now));
                                else {
                                    Intent i = new Intent(MainActivity.this, EditActivity.class);
                                    i.putExtra(WidgetProvider.EXTRA_ID, t.id);
                                    startActivity(i);
                                }
                            }
                        })
                .show();
    }

    private View taskRow(final Logic.Task t, long now) {
        boolean overdue = t.due < now;
        LinearLayout row = Ui.row(this);
        row.setMinimumHeight(Ui.dp(this, 56));
        row.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));

        CheckBox cb = new CheckBox(this);
        cb.setContentDescription("Tandai selesai: " + t.title);
        cb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Repo.complete(MainActivity.this, t.id);
                Toast.makeText(MainActivity.this, "Selesai: " + t.title, Toast.LENGTH_SHORT).show();
                renderList(false);
            }
        });
        cb.setButtonTintList(android.content.res.ColorStateList.valueOf(getColor(overdue ? R.color.ik_danger : R.color.ik_accent)));
        row.addView(cb);

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        String label = t.title;
        if (!Logic.REPEAT_NONE.equals(t.repeat)) label += "  \u21BB";
        if (Logic.REMIND_LOUD.equals(t.remind)) label += "  \uD83D\uDD14";
        title.setText(label);
        title.setTextSize(16);
        title.setTextColor(getColor(R.color.ik_text));
        TextView when = Ui.chip(this, Logic.relativeTime(t.due, now), overdue);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-2, -2);
        wl.setMargins(0, Ui.dp(this, 4), 0, 0);
        text.addView(title);
        text.addView(when, wl);
        text.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text, Ui.weight(1));

        row.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { copyMenu(t); return true; }
        });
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
