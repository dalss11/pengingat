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

import android.widget.RadioButton;
import android.widget.RadioGroup;

import java.util.List;

/** Pengaturan, cadangan, uji notifikasi, dan panduan agar pengingat tepat waktu. */
public class SettingsActivity extends BaseActivity {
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
        /* tampilan */
        card = Ui.section(this, root, "Tampilan");
        card.addView(Ui.label(this, "Tema"));
        card.addView(choice(new String[]{"Ikut sistem", "Terang", "Gelap"}, Store.theme(this), new Choice() {
            @Override public void on(int i) { Store.setTheme(SettingsActivity.this, i); WidgetProvider.refreshAll(SettingsActivity.this); recreate(); }
        }));
        card.addView(Ui.label(this, "Ukuran teks (aplikasi dan widget)"));
        card.addView(choice(new String[]{"Kecil", "Normal", "Besar", "Sangat besar"}, Store.textLevel(this), new Choice() {
            @Override public void on(int i) { Store.setTextLevel(SettingsActivity.this, i); WidgetProvider.refreshAll(SettingsActivity.this); recreate(); }
        }));
        card.addView(Ui.label(this, "Kaca widget"));
        card.addView(choice(new String[]{"Bening", "Sedang", "Pekat"}, Store.glassLevel(this), new Choice() {
            @Override public void on(int i) { Store.setGlassLevel(SettingsActivity.this, i); WidgetProvider.refreshAll(SettingsActivity.this); }
        }));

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
        Switch motionSw = new Switch(this);
        motionSw.setText("Bebek bergerak saat widget ditekan");
        motionSw.setChecked(Store.motionOn(this));
        motionSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) { Store.setMotionOn(SettingsActivity.this, on); }
        });
        card.addView(motionSw);
        card.addView(Ui.body(this, "Tekan bebek di widget untuk menyapanya. Kalau ditekan berkali-kali dia akan kesal. Gerakannya hanya beberapa detik, jadi tidak boros baterai."));
        card.addView(Ui.label(this, "Jam bebek (mulai dan selesai)"));
        addTimeRow(card, "Tidur", 0);
        addTimeRow(card, "Pagi semangat", 2);
        addTimeRow(card, "Makan siang", 4);
        addTimeRow(card, "Pulang (hari kerja)", 6);
        Button resetTimes = Ui.button(this, "Kembalikan jam bawaan");
        resetTimes.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.setDuckTimes(SettingsActivity.this, new Duck.Times());
                WidgetProvider.refreshAll(SettingsActivity.this);
                recreate();
            }
        });
        card.addView(resetTimes);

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
        Button copyList = Ui.button(this, "Salin daftar tugas");
        copyList.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.copy(SettingsActivity.this, "Daftar tugas", Export.list(Store.load(SettingsActivity.this), System.currentTimeMillis()));
            }
        });
        card.addView(copyList);
        backup.addView(copy, Ui.weight(1));
        backup.addView(restore, Ui.weight(1));
        card.addView(backup);

        setContentView(sv);
    }

    private interface Choice { void on(int index); }

    private RadioGroup choice(String[] labels, int current, final Choice cb) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.VERTICAL);
        final int[] ids = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(labels[i]);
            rb.setTextColor(getColor(R.color.ik_text));
            rb.setId(View.generateViewId());
            ids[i] = rb.getId();
            g.addView(rb);
        }
        g.check(ids[Math.max(0, Math.min(current, ids.length - 1))]);
        g.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup group, int checkedId) {
                for (int i = 0; i < ids.length; i++) if (ids[i] == checkedId) { cb.on(i); return; }
            }
        });
        return g;
    }

    private static String hhmm(int minutes) {
        return (minutes / 60 < 10 ? "0" : "") + (minutes / 60) + ":" + (minutes % 60 < 10 ? "0" : "") + (minutes % 60);
    }

    private static int getTime(Duck.Times t, int slot) {
        switch (slot) {
            case 0: return t.sleepStart; case 1: return t.sleepEnd;
            case 2: return t.morningStart; case 3: return t.morningEnd;
            case 4: return t.lunchStart; case 5: return t.lunchEnd;
            case 6: return t.homeStart; default: return t.homeEnd;
        }
    }

    private static void setTime(Duck.Times t, int slot, int v) {
        switch (slot) {
            case 0: t.sleepStart = v; break; case 1: t.sleepEnd = v; break;
            case 2: t.morningStart = v; break; case 3: t.morningEnd = v; break;
            case 4: t.lunchStart = v; break; case 5: t.lunchEnd = v; break;
            case 6: t.homeStart = v; break; default: t.homeEnd = v; break;
        }
    }

    /** Satu baris: nama kegiatan, tombol jam mulai, tombol jam selesai. */
    private void addTimeRow(LinearLayout card, String name, final int firstSlot) {
        LinearLayout row = Ui.row(this);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(getColor(R.color.ik_text));
        row.addView(n, Ui.weight(1.3f));
        for (int k = 0; k < 2; k++) {
            final int slot = firstSlot + k;
            final Button b = Ui.button(this, hhmm(getTime(Store.duckTimes(this), slot)));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    final Duck.Times cur = Store.duckTimes(SettingsActivity.this);
                    int m = getTime(cur, slot);
                    new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                        @Override public void onTimeSet(android.widget.TimePicker p, int h, int min) {
                            setTime(cur, slot, h * 60 + min);
                            Store.setDuckTimes(SettingsActivity.this, cur);
                            b.setText(hhmm(h * 60 + min));
                            WidgetProvider.refreshAll(SettingsActivity.this);
                        }
                    }, m / 60, m % 60, true).show();
                }
            });
            row.addView(b, Ui.weight(1));
        }
        card.addView(row);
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
