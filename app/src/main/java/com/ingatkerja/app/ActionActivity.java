package com.ingatkerja.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Tanpa tampilan: menerima ketukan dari daftar widget (centang atau ubah). */
public class ActionActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        String id = in.getStringExtra(WidgetProvider.EXTRA_ID);
        String kind = in.getStringExtra(WidgetProvider.EXTRA_KIND);
        if (id != null && "check".equals(kind)) {
            Repo.complete(this, id);
            WidgetProvider.flap(this);
            Toast.makeText(getApplicationContext(), "Selesai", Toast.LENGTH_SHORT).show();
        } else if (id != null && "edit".equals(kind)) {
            Intent edit = new Intent(this, EditActivity.class);
            edit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            edit.putExtra(WidgetProvider.EXTRA_ID, id);
            startActivity(edit);
        }
        finish();
    }
}
