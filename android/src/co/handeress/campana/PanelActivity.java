package co.handeress.campana;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Escoger qué mandar y abrir WhatsApp Business con todo listo. El último Enviar siempre lo toca Andrés allá. */
public final class PanelActivity extends Activity {
    private WebView web; private String dat = "{}";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); Datos.sembrar(this);
        if (paquete(getIntent())) return;
        JSONObject d = new JSONObject(); try { d.put("items", Datos.items(this)).put("contactos", Datos.contactos(this)).put("ahora", LocalDateTime.now().toString()); String a = getIntent().getAction(); if (Intent.ACTION_SEND.equals(a) || Intent.ACTION_SEND_MULTIPLE.equals(a)) d.put("chat", chat(getIntent())); } catch (Exception e) { }
        dat = d.toString();
        FrameLayout f = new FrameLayout(this); f.setBackgroundColor(Color.argb(110, 0, 0, 0)); web = Web.crear(this, this::finish); web.setBackgroundColor(Color.TRANSPARENT); f.addView(web); setContentView(f);
        if (Build.VERSION.SDK_INT >= 30) { getWindow().setDecorFitsSystemWindows(false); f.setOnApplyWindowInsetsListener((v, i) -> { Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime()); v.setPadding(s.left, s.top, s.right, s.bottom); return WindowInsets.CONSUMED; }); }
        web.addJavascriptInterface(new Puente(), "Panel"); web.loadUrl("https://" + Web.HOST + "/panel.html");
    }
    @Override public void onBackPressed() { web.evaluateJavascript("window.atras?atras():false", s -> { if (!"true".equals(s)) finish(); }); }
    @Override protected void onDestroy() { if (web != null) web.destroy(); super.onDestroy(); }

    /** Chat exportado desde WhatsApp ("Exportar chat" → Campaña): el .txt, suelto o dentro de un .zip. Se lee aquí, no se copia a ninguna parte. */
    private JSONObject chat(Intent i) throws Exception {
        ArrayList<Uri> l = new ArrayList<>(); if (i.getExtras() != null) { Object x = i.getExtras().get(Intent.EXTRA_STREAM); if (x instanceof Uri) l.add((Uri) x); else if (x instanceof ArrayList) for (Object y : (ArrayList<?>) x) if (y instanceof Uri) l.add((Uri) y); }
        String asunto = String.valueOf(i.getStringExtra(Intent.EXTRA_SUBJECT));
        for (Uri u : l) {
            if (!"content".equals(u.getScheme())) continue; String n = nombre(u); byte[] b; try (InputStream s = getContentResolver().openInputStream(u)) { b = lee(s); }
            if (b.length > 3 && b[0] == 'P' && b[1] == 'K') { try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(b))) { ZipEntry e; while ((e = z.getNextEntry()) != null) if (e.getName().toLowerCase().endsWith(".txt")) return new JSONObject().put("nombre", n).put("asunto", asunto).put("interno", e.getName()).put("texto", new String(lee(z), StandardCharsets.UTF_8)); } continue; }
            String t = new String(b, StandardCharsets.UTF_8); if (n.toLowerCase().endsWith(".txt") || t.contains(" - ")) return new JSONObject().put("nombre", n).put("asunto", asunto).put("texto", t);
        }
        CharSequence t = i.getCharSequenceExtra(Intent.EXTRA_TEXT); return new JSONObject().put("nombre", "").put("asunto", asunto).put("texto", t == null ? "" : t.toString());
    }
    /** El ZIP de actualización compartido a Campaña desde Descargas o el chat. */
    private boolean paquete(Intent i) {
        if (!Intent.ACTION_SEND.equals(i.getAction()) || i.getExtras() == null || !(i.getExtras().get(Intent.EXTRA_STREAM) instanceof Uri)) return false; Uri u = (Uri) i.getExtras().get(Intent.EXTRA_STREAM); if (!"content".equals(u.getScheme())) return false;
        try (InputStream s = getContentResolver().openInputStream(u)) { byte[] b = lee(s); if (b.length < 4 || b[0] != 'P' || !Paquete.es(b)) return false; String r = Paquete.pone(this, b); android.util.Log.i("CAMPANA", "Actualización: " + (r.isEmpty() ? "entró" : r)); aviso(r.isEmpty() ? "Campaña quedó actualizada" : r); if (r.isEmpty()) startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)); finish(); return true; } catch (Exception e) { return false; }
    }
    private static byte[] lee(InputStream s) throws java.io.IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while (o.size() < 40000000 && (n = s.read(b)) > 0) o.write(b, 0, n); return o.toByteArray(); }
    private String nombre(Uri u) { try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) { if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0); } catch (RuntimeException e) { } return String.valueOf(u.getLastPathSegment()); }

    final class Puente {
        @JavascriptInterface public String datos() { return dat; }
        @JavascriptInterface public void cerrar() { runOnUiThread(PanelActivity.this::finish); }
        @JavascriptInterface public void plantilla(String j) { Datos.guardaPlantilla(PanelActivity.this, j); }
        @JavascriptInterface public void registrar(String r) { runOnUiThread(() -> { try { Datos.ponContacto(PanelActivity.this, new JSONObject(r)); Datos.sincronizar(PanelActivity.this, true); aviso("Contacto registrado"); } catch (Exception e) { } finish(); }); }
        @JavascriptInterface public void enviar(String r) { runOnUiThread(() -> { try { manda(new JSONObject(r)); } catch (Exception e) { aviso("No se pudo abrir WhatsApp Business"); } }); }
    }
    private void aviso(String t) { Toast.makeText(getApplicationContext(), t, Toast.LENGTH_LONG).show(); }
    private void manda(JSONObject o) throws Exception {
        String texto = o.optString("texto").trim(), num = o.optString("numero").replaceAll("\\D", ""); JSONArray l = o.optJSONArray("imgs"); ArrayList<Uri> im = new ArrayList<>(); String tipo = "image/jpeg"; JSONArray dc = o.optJSONArray("docs");
        for (int i = 0; l != null && i < l.length(); i++) { String n = l.getString(i); if (Datos.IMG.matcher(n).matches() && Datos.imagen(this, n).exists()) im.add(Imagenes.uri(n)); }
        if (l != null && l.length() != im.size()) { aviso("Faltan imágenes por bajar. Abre Campaña con internet y repite"); return; }
        // WhatsApp no recibe fotos y PDF en el mismo envío: si van los dos, primero las fotos.
        if (dc != null && dc.length() > 0) { if (im.isEmpty()) { tipo = "application/pdf"; for (int i = 0; i < dc.length(); i++) { JSONObject x = dc.getJSONObject(i); if (Datos.ARC.matcher(x.optString("n")).matches() && Datos.imagen(this, x.optString("n")).exists()) im.add(Imagenes.uri(x.optString("n"), x.optString("nombre", "Documento.pdf"))); } if (im.size() != dc.length()) { aviso("Falta un PDF en el celular"); return; } } else aviso("El PDF va aparte: después de enviar las fotos, vuelve y escoge solo el PDF"); }
        if (!texto.isEmpty()) ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Ficha", texto));
        Intent i;
        if (im.isEmpty() && !num.isEmpty()) i = new Intent(Intent.ACTION_VIEW, new Uri.Builder().scheme("whatsapp").authority("send").appendQueryParameter("phone", num).appendQueryParameter("text", texto).build());
        else {
            i = new Intent(im.size() > 1 ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND).setType(im.isEmpty() ? "text/plain" : tipo); if (!texto.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, texto);
            if (im.size() == 1) i.putExtra(Intent.EXTRA_STREAM, im.get(0)); else if (im.size() > 1) i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, im);
            if (!im.isEmpty()) { ClipData c = ClipData.newRawUri("Ficha", im.get(0)); for (int k = 1; k < im.size(); k++) c.addItem(new ClipData.Item(im.get(k))); i.setClipData(c); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            if (!num.isEmpty()) i.putExtra("jid", num + "@s.whatsapp.net");
        }
        startActivity(i.setPackage(Datos.WA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        JSONObject r = o.optJSONObject("registro");
        if (r != null) { LocalDateTime n = LocalDateTime.now(); JSONArray e = r.optJSONArray("envios"); if (e == null) r.put("envios", e = new JSONArray()); e.put(new JSONObject().put("fecha", n.toLocalDate().toString()).put("hora", n.toLocalTime().toString().substring(0, 5)).put("contenido", o.optJSONArray("contenido")).put("imagenes", tipo.startsWith("image") ? im.size() : 0).put("docs", tipo.startsWith("image") ? new JSONArray() : Datos.nombres(dc)).put("links", o.optJSONArray("links")).put("mensaje", texto).put("prod", r.optString("prod")).put("texto", !texto.isEmpty())); Datos.seguimiento(this, r); Datos.ponContacto(this, r); Datos.sincronizar(this, true); }
        finish();
    }
}
