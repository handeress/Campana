package com.whatsapp.w4b;
import android.app.Activity; import android.content.Intent; import android.net.Uri; import android.os.Bundle; import android.view.View; import android.widget.*; import java.io.InputStream; import java.util.*;
public class Recibe extends Activity {
    String a; int n;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); ArrayList<Uri> u = getIntent().getParcelableArrayListExtra(Intent.EXTRA_STREAM); if (u == null) { u = new ArrayList<>(); u.add((Uri) getIntent().getParcelableExtra(Intent.EXTRA_STREAM)); } int by = 0;
        for (Uri x : u) try (InputStream i = getContentResolver().openInputStream(x)) { android.graphics.Bitmap m = android.graphics.BitmapFactory.decodeStream(i); by += m.getWidth(); n++; } catch (Exception e) { android.util.Log.e("FALSO", "no abre " + x, e); }
        String j = getIntent().getStringExtra("jid"); android.util.Log.i("FALSO", "RECIBE " + n + " imagenes, ancho " + by + ", jid " + j); if (j != null) { a = Chat.nombre; previa(); } else lista(); }
    void lista() { LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setFitsSystemWindows(true); ImageButton s = boton(); s.setVisibility(8); s.setOnClickListener(v -> previa());
        for (String c : new String[]{"Otra Persona", Chat.nombre, "Tercero"}) { LinearLayout f = new LinearLayout(this); f.setClickable(true); f.setPadding(40, 40, 40, 40); TextView t = new TextView(this); t.setId(R.id.contactpicker_row_name); t.setText(c); f.addView(t); f.setOnClickListener(v -> { a = c; s.setVisibility(0); }); l.addView(f); } l.addView(s); setContentView(l); }
    ImageButton boton() { ImageButton s = new ImageButton(this); s.setId(R.id.send); s.setContentDescription("Enviar"); s.setImageResource(android.R.drawable.ic_menu_send); return s; }
    void previa() { LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setFitsSystemWindows(true); TextView t = new TextView(this); t.setText("Vista previa de " + n); l.addView(t); ImageButton s = boton(); s.setOnClickListener(v -> { android.util.Log.i("FALSO", "IMAGENES " + n + " a " + a); Chat.F.add(new String[]{"img", n + " imágenes", Chat.hora(), null}); startActivity(new Intent(this, Chat.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)); finish(); }); l.addView(s); setContentView(l); }
}
