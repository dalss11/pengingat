package com.ingatkerja.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.CompoundButton;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Pengaturan, cadangan, uji notifikasi, dan panduan agar pengingat tepat waktu. */
public class SettingsActivity extends Activity {
    private Button morningBtn, eveningBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Pengaturan");
        Ui.screen(this);
        int pad = Ui.dp(this, 20);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad / 2, pad, pad * 2);
        sv.addView(root);

        LinearLayout card;
        /* bebek */
        card = Ui.section(this, root, "Bebek");
        Switch duckSw = new Switch(this);
        duckSw.setText("Tampilkan bebek");
        duckSw.setChecked(Store.duckOn(this));
        duckSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Store.setDuckOn(SettingsActivity.this, on);
                WidgetProvider.refreshAll(SettingsActivity.this);
            }
        });
        card.addView(duckSw);
        Switch phraseSw = new Switch(this);
        phraseSw.setText("Tampilkan kalimat bebek");
        phraseSw.setChecked(Store.phraseOn(this));
        phraseSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Store.setPhraseOn(SettingsActivity.this, on);
                WidgetProvider.refreshAll(SettingsActivity.this);
            }
        });
        card.addView(phraseSw);

        /* jam ringkasan */
        card = Ui.section(this, root, "Jam ringkasan");
        card.addView(Ui.body(this, "Ringkasan pagi memberi tahu jumlah tugas hari ini. Cek malam mengingatkan yang belum selesai."));
        LinearLayout times = Ui.row(this);
        morningBtn = Ui.button(this, "");
        eveningBtn = Ui.button(this, "");
        morningBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickTime(true); }
        });
        eveningBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickTime(false); }
        });
        times.addView(morningBtn, Ui.weight(1));
        times.addView(eveningBtn, Ui.weight(1));
        card.addView(times);
        refreshTimes();

        /* uji notifikasi */
        card = Ui.section(this, root, "Coba notifikasi");
        card.addView(Ui.body(this, "Tekan untuk memastikan notifikasi dan nada kerasnya berfungsi di HP-mu."));
        LinearLayout tests = Ui.row(this);
        Button t1 = Ui.button(this, "Coba biasa");
        Button t2 = Ui.button(this, "Coba keras");
        t1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Notifier.postTest(SettingsActivity.this, false); }
        });
        t2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Notifier.postTest(SettingsActivity.this, true); }
        });
        tests.addView(t1, Ui.weight(1));
        tests.addView(t2, Ui.weight(1));
        card.addView(tests);

        /* panduan */
        card = Ui.section(this, root, "Agar pengingat tidak telat");
        card.addView(Ui.body(this,
                "HP Infinix suka menghentikan aplikasi di latar belakang untuk menghemat baterai. "
                        + "Lakukan langkah berikut sekali saja:\n\n"
                        + "1. Izinkan notifikasi.\n"
                        + "2. Beri izin alarm tepat waktu.\n"
                        + "3. Atur baterai aplikasi ini ke \"Tanpa batasan\" atau \"Jangan dioptimalkan\".\n"
                        + "4. Di menu Mulai otomatis (Autostart) milik XOS, nyalakan Ingat Kerja. Nama menunya bisa sedikit berbeda, "
                        + "biasanya ada di aplikasi Phone Master atau di Pengaturan, bagian Baterai.\n"
                        + "5. Buka daftar aplikasi terbaru, tekan lama kartu Ingat Kerja, lalu pilih Kunci.\n\n"
                        + "Setelah itu tekan \"Coba keras\" di atas dan pastikan nadanya berbunyi."));
        card.addView(guideButton("Pengaturan notifikasi", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                launch(i);
            }
        }));
        card.addView(guideButton("Izin alarm tepat waktu", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 31) {
                    launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                } else {
                    Toast.makeText(SettingsActivity.this, "Di versi Android ini izin sudah otomatis.", Toast.LENGTH_SHORT).show();
                }
            }
        }));
        card.addView(guideButton("Pengaturan baterai", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.dismissBatteryBanner(SettingsActivity.this);
                launch(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        }));
        card.addView(guideButton("Info aplikasi", new View.OnClickListener() {
            @Override public void onClick(View v) {
                launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        }));

        /* cadangan */
        card = Ui.section(this, root, "Cadangan");
        card.addView(Ui.body(this, "Salin teks cadangan dan simpan di catatan atau chat sendiri. Dipakai kalau ganti HP atau memasang ulang."));
        LinearLayout backup = Ui.row(this);
        Button copy = Ui.button(this, "Salin cadangan");
        Button restore = Ui.button(this, "Pulihkan");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { copyBackup(); }
        });
        restore.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { restoreDialog(); }
        });
        backup.addView(copy, Ui.weight(1));
        backup.addView(restore, Ui.weight(1));
        card.addView(backup);

        setContentView(sv);
    }

    private Button guideButton(String text, View.OnClickListener l) {
        Button b = Ui.button(this, text);
        b.setOnClickListener(l);
        return b;
    }

    private void launch(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            } catch (Exception e2) {
                Toast.makeText(this, "Buka Pengaturan HP, lalu Aplikasi, lalu Ingat Kerja.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void refreshTimes() {
        morningBtn.setText("Pagi  " + Store.getMorning(this));
        eveningBtn.setText("Malam  " + Store.getEvening(this));
    }

    private void pickTime(final boolean morning) {
        String cur = morning ? Store.getMorning(this) : Store.getEvening(this);
        int h = Integer.parseInt(cur.substring(0, 2)), m = Integer.parseInt(cur.substring(3, 5));
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(android.widget.TimePicker view, int hour, int minute) {
                String v = (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
                if (morning) Store.setMorning(SettingsActivity.this, v); else Store.setEvening(SettingsActivity.this, v);
                Scheduler.schedule(SettingsActivity.this);
                refreshTimes();
            }
        }, h, m, true).show();
    }

    private void copyBackup() {
        List<Logic.Task> tasks = Store.load(this);
        String text = Backup.export(tasks, Store.getMorning(this), Store.getEvening(this), System.currentTimeMillis());
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Cadangan Ingat Kerja", text));
        Toast.makeText(this, "Cadangan disalin (" + tasks.size() + " tugas). Tempel di catatan untuk menyimpannya.", Toast.LENGTH_LONG).show();
    }

    private void restoreDialog() {
        final EditText input = new EditText(this);
        input.setHint("Tempel teks cadangan di sini");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(5);
        input.setGravity(android.view.Gravity.TOP);
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence clip = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (clip != null && clip.toString().contains("ingat-kerja")) input.setText(clip);
        }
        new AlertDialog.Builder(this)
                .setTitle("Pulihkan dari cadangan")
                .setView(input)
                .setPositiveButton("Lanjut", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { confirmRestore(input.getText().toString()); }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void confirmRestore(String text) {
        final Backup.Result r = Backup.parse(text);
        if (!r.ok) {
            new AlertDialog.Builder(this).setMessage(r.error).setPositiveButton("Mengerti", null).show();
            return;
        }
        int now = Store.load(this).size();
        new AlertDialog.Builder(this)
                .setMessage("Ganti " + now + " tugas saat ini dengan " + r.tasks.size() + " tugas dari cadangan?")
                .setPositiveButton("Ya, ganti", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Repo.replaceAll(SettingsActivity.this, r.tasks, r.morning, r.evening);
                        refreshTimes();
                        Toast.makeText(SettingsActivity.this, "Data dipulihkan: " + r.tasks.size() + " tugas.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}
