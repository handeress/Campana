package co.handeress.campana;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Base64;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.FrameLayout;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private WebView web; private ValueCallback<Uri[]> escoge; private volatile String ver = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout f = new FrameLayout(this); f.setBackgroundColor(Color.parseColor("#f4f1ea")); web = Web.crear(this, this::recreate); web.setBackgroundColor(Color.parseColor("#f4f1ea")); f.addView(web); setContentView(f);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            f.setOnApplyWindowInsetsListener((v, i) -> { Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime()); v.setPadding(s.left, s.top, s.right, s.bottom); return WindowInsets.CONSUMED; });
        }
        Datos.sembrar(this); Aviso.poner(this); Recordatorio.programa(this); Recordatorio.vigila(this); ver = String.valueOf(getIntent().getStringExtra("ver"));
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (escoge != null) escoge.onReceiveValue(null); escoge = cb; String[] a = p.getAcceptTypes(); String t = a != null && a.length > 0 && a[0].contains("/") ? a[0] : "*/*";
                try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(t).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 1); return true; } catch (RuntimeException e) { escoge = null; return false; }
            }
        });
        web.addJavascriptInterface(new Puente(), "Android");
        web.loadUrl("https://" + Web.HOST + "/index.html");
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
    }
    @Override protected void onActivityResult(int q, int r, Intent d) {
        super.onActivityResult(q, r, d); if (q != 1 || escoge == null) return; Uri[] u = null;
        if (r == RESULT_OK && d != null) { ClipData c = d.getClipData(); if (c != null) { u = new Uri[c.getItemCount()]; for (int i = 0; i < u.length; i++) u[i] = c.getItemAt(i).getUri(); } else if (d.getData() != null) u = new Uri[]{d.getData()}; }
        escoge.onReceiveValue(u); escoge = null;
    }
    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { Aviso.poner(this); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); ver = String.valueOf(i.getStringExtra("ver")); }
    @Override protected void onResume() { super.onResume(); Arranque.revive(this); web.onResume(); Datos.sincronizar(this, false); web.evaluateJavascript("window.volvio&&volvio()", null); }
    @Override protected void onPause() { web.evaluateJavascript("window.sale&&sale()", null); super.onPause(); }
    @Override public void onBackPressed() { web.evaluateJavascript("window.atras?atras():false", s -> { if (!"true".equals(s)) finish(); }); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }

    final class Puente {
        @JavascriptInterface public String estado() {
            try { return new JSONObject().put("servicio", Servicio.vivo != null).put("apagado", Datos.apagado(MainActivity.this)).put("porque", Datos.porque(MainActivity.this)).put("igual", Datos.pref(MainActivity.this).getBoolean("igual", false)).put("activado", Arranque.activado(MainActivity.this)).put("puede", Arranque.puede(MainActivity.this)).put("inicio", Xiaomi.inicio(MainActivity.this)).put("bateria", getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())).put("ventanas", Xiaomi.ventanas(MainActivity.this)).put("error", Datos.error).put("ultimo", Datos.pref(MainActivity.this).getLong("ultimo", 0)).put("porSubir", Datos.pref(MainActivity.this).getLong("sucio", 0) != 0).toString(); } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public void llave(String k) { Datos.pref(MainActivity.this).edit().putString("llave", k).commit(); Datos.sincronizar(MainActivity.this, true); }
        @JavascriptInterface public String llaveGuardada() { return Datos.pref(MainActivity.this).getString("llave", ""); }
        /** La página ya editó: el botón usa lo nuevo de una, sin esperar a GitHub. */
        @JavascriptInterface public void datos(String j) { try { JSONObject o = new JSONObject(j); if (o.has("items")) Datos.unirFichas(MainActivity.this, o); } catch (Exception e) { } }
        @JavascriptInterface public void imagen(String n, String b64) { try { if (Datos.ARC.matcher(n).matches()) Datos.escribir(Datos.imagen(MainActivity.this, n), Base64.decode(b64, Base64.DEFAULT)); } catch (Exception e) { Datos.error = "El celular no dejó guardar el archivo"; } }
        @JavascriptInterface public String fichas() { return Datos.items(MainActivity.this).toString(); }
        @JavascriptInterface public void permiso() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        @JavascriptInterface public void ventanas() { runOnUiThread(() -> Xiaomi.abre(MainActivity.this)); }
        @JavascriptInterface public void infoApp() { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        @JavascriptInterface public String diagnostico() { return Arranque.cierres(MainActivity.this) + Datos.pref(MainActivity.this).getString("diag", "Todavía no hay diagnóstico. Abre un chat en WhatsApp Business."); }
        @JavascriptInterface public void panel() { startActivity(new Intent(MainActivity.this, PanelActivity.class)); }
        @JavascriptInterface public String contactos() { return Datos.contactos(MainActivity.this).toString(); }
        @JavascriptInterface public void contacto(String j) { try { Datos.ponContacto(MainActivity.this, new JSONObject(j)); Datos.sincronizar(MainActivity.this, true); } catch (Exception e) { } }
        @JavascriptInterface public void sincronizar() { Datos.sincronizar(MainActivity.this, true); }
        /** Apagado: el botón no sale, no lee ningún chat y no registra nada. */
        @JavascriptInterface public void apagar(boolean si) { Datos.apaga(MainActivity.this, si); if (!si) runOnUiThread(() -> Arranque.revive(MainActivity.this)); }
        @JavascriptInterface public void inicio() { runOnUiThread(() -> Xiaomi.abreInicio(MainActivity.this)); }
        @SuppressLint("BatteryLife") @JavascriptInterface public void bateria() { runOnUiThread(() -> { try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); } catch (RuntimeException e) { } }); }
        /** Android pregunta si agrega el acceso rápido; en los que no preguntan, se agrega a mano. */
        @JavascriptInterface public boolean azulejo() { if (Build.VERSION.SDK_INT < 33) return false; runOnUiThread(() -> { try { getSystemService(android.app.StatusBarManager.class).requestAddTileService(new android.content.ComponentName(MainActivity.this, Azulejo.class), "Campaña", android.graphics.drawable.Icon.createWithResource(MainActivity.this, R.drawable.boton), getMainExecutor(), r -> { }); } catch (RuntimeException e) { } }); return true; }
        @JavascriptInterface public String verQue() { String v = ver; ver = ""; return v; }
        @JavascriptInterface public String actualizar(String b64) { return Paquete.pone(MainActivity.this, Base64.decode(b64, Base64.DEFAULT)); }
        @JavascriptInterface public void reinicia() { runOnUiThread(MainActivity.this::recreate); }
        @JavascriptInterface public void abrir(String n, String nombre) { if (!Datos.ARC.matcher(n).matches()) return; runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Imagenes.uri(n, nombre), "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); } catch (RuntimeException e) { android.widget.Toast.makeText(MainActivity.this, "No hay con qué abrir el PDF", android.widget.Toast.LENGTH_LONG).show(); } }); }
        @JavascriptInterface public void chat(String num) { runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=" + num.replaceAll("\\D", ""))).setPackage(Datos.WA)); } catch (RuntimeException e) { } }); }
        @JavascriptInterface public void whatsapp() { Intent i = getPackageManager().getLaunchIntentForPackage(Datos.WA); if (i != null) startActivity(i); }
        @JavascriptInterface public void copiar(String t) { runOnUiThread(() -> ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Campaña", t))); }
        @JavascriptInterface public void compartir(String nombre, String t) { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, nombre).putExtra(Intent.EXTRA_TEXT, t), nombre)); }
    }
}
