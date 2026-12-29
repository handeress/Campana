package com.whatsapp.w4b;
import android.app.Activity; import android.content.*; import android.net.Uri; import android.os.Bundle; import android.widget.*; import java.io.*; import java.util.*;
/** WhatsApp de mentiras para probar Campaña. NO es WhatsApp ni se instala en el celular de Andrés. */
public class Chat extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); pinta(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); pinta(i); }
    void pinta(Intent i) { TextView t = new TextView(this); t.setFitsSystemWindows(true); t.setTextSize(20); t.setBackgroundColor(0xffefeae2); t.setText("Chat de prueba"); setContentView(t); String e = i.getStringExtra("exporta"); if (e == null) return;
        try { String n = "Chat de WhatsApp con " + e.replace('_', ' ') + ".txt"; try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(getCacheDir(), n)), "UTF-8")) { w.write(new String(android.util.Base64.decode(i.getStringExtra("texto"), 0), "UTF-8")); }
            ArrayList<Uri> l = new ArrayList<>(); l.add(new Uri.Builder().scheme("content").authority("com.whatsapp.w4b.prueba").appendPath(n).build()); Intent s = new Intent(Intent.ACTION_SEND_MULTIPLE).setType("text/*").putExtra(Intent.EXTRA_SUBJECT, n.replace(".txt", "")).putExtra(Intent.EXTRA_TEXT, "El historial del chat se adjuntó a este correo").putParcelableArrayListExtra(Intent.EXTRA_STREAM, l).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            s.setClipData(ClipData.newRawUri("", l.get(0))); s.setPackage("co.handeress.campana"); startActivity(s); } catch (IOException x) { android.util.Log.e("FALSO", "exporta", x); } }
}
