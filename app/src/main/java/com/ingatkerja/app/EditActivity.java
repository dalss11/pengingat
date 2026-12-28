package com.ingatkerja.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.UUID;

/** Formulir tambah atau ubah tugas. */
public class EditActivity extends BaseActivity {
    private static final String[] REPEAT_LABELS = {"Tidak", "Setiap hari", "Setiap minggu"};
    private static final String[] REPEAT_VALUES = {Logic.REPEAT_NONE, Logic.REPEAT_DAILY, Logic.REPEAT_WEEKLY};

    private EditText title, notes;
    private Button dateBtn, timeBtn;
    private TextView hint;
    private RadioButton rbNormal, rbLoud;
    private Spinner repeat;
    private long due;
    private String editId;
    private Logic.Task original;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        editId = getIntent().getStringExtra(WidgetProvider.EXTRA_ID);
        if (editId != null) {
            for (Logic.Task t : Store.load(this)) if (t.id.equals(editId)) original = t;
            if (original == null) { finish(); return; }
        }
        setTitle(original == null ? "Tugas baru" : "Ubah tugas");
        long now = System.currentTimeMillis();
        due = original != null ? original.due : Logic.defaultFormDue(now);

        Ui.screen(this);
        int pad = Ui.dp(this, 16);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        sv.addView(page);
        TextView head = new TextView(this);
        head.setText(original == null ? "Tugas baru" : "Ubah tugas");
        head.setTextSize(28);
        head.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        head.setTextColor(getColor(R.color.ik_text));
        head.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 10));
        page.addView(head);
        LinearLayout root = Ui.card(this);
        page.addView(root);

        root.addView(Ui.label(this, "Judul"));
        title = new EditText(this);
        title.setHint("Misalnya: Kirim laporan ke atasan");
        title.setSingleLine(true);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
        if (original != null) title.setText(original.title);
        Ui.input(this, title);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        root.addView(Ui.label(this, "Tenggat"));
        LinearLayout quick = Ui.row(this);
        quick.addView(quickButton("Hari ini", "today"), Ui.weight(1));
        quick.addView(quickButton("Besok", "tomorrow"), Ui.weight(1));
        quick.addView(quickButton("Minggu depan", "week"), Ui.weight(1));
        root.addView(quick);

        LinearLayout when = Ui.row(this);
        dateBtn = Ui.button(this, "");
        timeBtn = Ui.button(this, "");
        when.addView(dateBtn, Ui.weight(1.4f));
        when.addView(timeBtn, Ui.weight(1));
        root.addView(when);
        hint = Ui.body(this, "");
        root.addView(hint);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickDate(); }
        });
        timeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickTime(); }
        });

        root.addView(Ui.label(this, "Pengingat"));
        RadioGroup group = new RadioGroup(this);
        rbNormal = new RadioButton(this);
        rbNormal.setId(View.generateViewId());
        rbNormal.setText("Notifikasi biasa (1 jam sebelum dan saat tenggat)");
        rbLoud = new RadioButton(this);
        rbLoud.setId(View.generateViewId());
        rbLoud.setText("Keras (saat tenggat berbunyi nyaring)");
        group.addView(rbNormal);
        group.addView(rbLoud);
        boolean loud = original != null && Logic.REMIND_LOUD.equals(original.remind);
        group.check(loud ? rbLoud.getId() : rbNormal.getId());
        root.addView(group);

        root.addView(Ui.label(this, "Ulangi"));
        repeat = new Spinner(this);
        repeat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, REPEAT_LABELS));
        if (original != null) {
            for (int i = 0; i < REPEAT_VALUES.length; i++) if (REPEAT_VALUES[i].equals(original.repeat)) repeat.setSelection(i);
        }
        root.addView(repeat, new LinearLayout.LayoutParams(-1, Ui.dp(this, 48)));

        root.addView(Ui.label(this, "Catatan"));
        notes = new EditText(this);
        notes.setHint("Tambahan yang perlu diingat");
        notes.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        notes.setMinLines(3);
        notes.setGravity(android.view.Gravity.TOP);
        notes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1000)});
        if (original != null) notes.setText(original.notes);
        Ui.input(this, notes);
        root.addView(notes, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = Ui.row(this);
        actions.setPadding(0, Ui.dp(this, 20), 0, 0);
        if (original != null) {
            Button del = Ui.button(this, "Hapus");
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { confirmDelete(); }
            });
            actions.addView(del, Ui.weight(1));
        }
        Button cancel = Ui.button(this, "Batal");
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        Button save = Ui.primary(this, "Simpan");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        actions.addView(cancel, Ui.weight(1));
        actions.addView(save, Ui.weight(1));
        root.addView(actions);

        setContentView(sv);
        refreshDue();
    }

    private Button quickButton(String text, final String kind) {
        Button b = Ui.button(this, text);
        b.setTextSize(13);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                due = Logic.quickDue(kind, System.currentTimeMillis(), Logic.clock(due));
                refreshDue();
            }
        });
        return b;
    }

    private void refreshDue() {
        long now = System.currentTimeMillis();
        dateBtn.setText(Logic.dateLabel(due, now));
        timeBtn.setText(Logic.clock(due));
        boolean late = due < now;
        hint.setText(Logic.relativeTime(due, now) + (late ? ". Jam ini sudah lewat, tugas langsung masuk Terlambat." : ""));
        hint.setTextColor(getColor(late ? R.color.ik_danger : R.color.ik_muted));
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(due);
        final int hour = c.get(Calendar.HOUR_OF_DAY), minute = c.get(Calendar.MINUTE);
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                Long ms = Logic.fromParts(y, m + 1, d, hour, minute);
                if (ms != null) { due = ms; refreshDue(); }
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime() {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis(due);
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override public void onTimeSet(android.widget.TimePicker view, int h, int m) {
                Long ms = Logic.fromParts(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), h, m);
                if (ms != null) { due = ms; refreshDue(); }
            }
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void save() {
        Logic.Task t = new Logic.Task();
        t.id = original != null ? original.id : UUID.randomUUID().toString();
        t.title = title.getText().toString().trim();
        t.due = due;
        t.remind = rbLoud.isChecked() ? Logic.REMIND_LOUD : Logic.REMIND_NORMAL;
        t.repeat = REPEAT_VALUES[Math.max(0, repeat.getSelectedItemPosition())];
        t.notes = notes.getText().toString().trim();
        if (original != null) {
            t.done = original.done;
            t.doneAt = original.doneAt;
            t.lastDoneAt = original.lastDoneAt;
        }
        String err = Logic.validate(t);
        if (err != null) {
            title.setError(err);
            title.requestFocus();
            return;
        }
        Repo.upsert(this, t);
        Toast.makeText(this, original == null ? "Tugas ditambahkan" : "Perubahan disimpan", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setMessage("Hapus tugas ini?")
                .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        Repo.delete(EditActivity.this, editId);
                        Toast.makeText(EditActivity.this, "Tugas dihapus", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton("Jangan hapus", null)
                .show();
    }
}
