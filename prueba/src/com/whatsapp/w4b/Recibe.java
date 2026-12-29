package com.whatsapp.w4b;
import android.app.Activity; import android.content.Intent; import android.net.Uri; import android.os.Bundle; import android.widget.TextView; import java.io.InputStream; import java.util.*;
public class Recibe extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); Intent i = getIntent(); String r; int n = 0;
        if (Intent.ACTION_VIEW.equals(i.getAction())) r = "ABRE numero " + i.getData().getQueryParameter("phone") + " texto " + i.getData().getQueryParameter("text");
        else { ArrayList<Uri> u = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM); if (u == null) { u = new ArrayList<>(); Object x = i.getParcelableExtra(Intent.EXTRA_STREAM); if (x != null) u.add((Uri) x); }
            for (Uri x : u) try (InputStream s = getContentResolver().openInputStream(x)) { if (android.graphics.BitmapFactory.decodeStream(s).getWidth() > 0) n++; } catch (Exception e) { android.util.Log.e("FALSO", "no abre " + x, e); }
            r = "RECIBE " + n + " imagenes, jid " + i.getStringExtra("jid") + " texto " + i.getStringExtra(Intent.EXTRA_TEXT); }
        android.util.Log.i("FALSO", r.replace('\n', '/')); TextView t = new TextView(this); t.setFitsSystemWindows(true); t.setTextSize(18); t.setText(r); setContentView(t); }
}
