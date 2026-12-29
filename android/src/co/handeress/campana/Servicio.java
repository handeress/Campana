package co.handeress.campana;

import android.accessibilityservice.AccessibilityService;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Botón flotante sobre el chat abierto de WhatsApp Business. Deja puestos el texto, las imágenes y los PDF en ese chat, en ese orden; Enviar siempre lo toca Andrés. */
public final class Servicio extends AccessibilityService {
    static final String WA = "com.whatsapp.w4b"; static volatile Servicio vivo;
    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm; private ImageView boton; private WindowManager.LayoutParams lb; private boolean visto, enviando; private FrameLayout caja; private WebView panel; private TextView letrero; private Lectura lec;
    private float dp;

    @Override protected void onServiceConnected() { vivo = this; dp = getResources().getDisplayMetrics().density; wm = (WindowManager) getSystemService(WINDOW_SERVICE); Datos.sembrar(this); Aviso.quitar(this); Recordatorio.programa(this); Recordatorio.vigila(this); Datos.sincronizar(this, true); luego(300); }
    @Override public void onInterrupt() { }
    @Override public boolean onUnbind(Intent i) { vivo = null; Aviso.poner(this); h.removeCallbacksAndMessages(null); esconde(); cierraPanel(); quitaLetrero(); return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED) { Envio v = envio; if (v != null && Lectura.esEnvio(e)) v.toco(); return; } if (!pend && !Datos.apagado(this)) luego(350); }
    static void cambio() { Servicio s = vivo; if (s != null) s.h.post(() -> { if (Datos.apagado(s)) { s.esconde(); s.cierraPanel(); } s.luego(200); }); }
    private Envio envio;
    private boolean pend; private final Runnable rev = () -> { pend = false; revisar(); };
    private void luego(int ms) { h.removeCallbacks(rev); pend = true; h.postDelayed(rev, ms); }

    private void revisar() {
        if (Datos.apagado(this)) { esconde(); return; }   // apagado no lee nada
        if (enviando || caja != null) return;
        AccessibilityNodeInfo r = getRootInActiveWindow(); Lectura l = Lectura.de(r);
        if (l != null) { lec = l; muestra(); anotaRespuestas(l); luego(1000); }   // mientras se ve, confirma que sigue en el chat
        else { esconde(); if (r != null && WA.contentEquals(String.valueOf(r.getPackageName())) && Lectura.uno(r, "entry") != null) diag(r, "veo el campo de escribir pero no el nombre del contacto"); }
    }
    private void diag(AccessibilityNodeInfo r, String que) { Datos.pref(this).edit().putString("diag", "Campaña " + version() + " · " + que + " · Android " + android.os.Build.VERSION.RELEASE + " · WhatsApp " + versionWA() + "\n" + Lectura.esqueleto(r)).apply(); }
    private String version() { try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "?"; } }
    private String versionWA() { try { return getPackageManager().getPackageInfo(WA, 0).versionName; } catch (Exception e) { return "?"; } }

    /* ---------- Botón ---------- */
    @SuppressLint("ClickableViewAccessibility") private void muestra() {
        if (visto) return;
        if (boton == null) {
            boton = new ImageView(this); boton.setImageResource(R.drawable.boton); int p = (int) (13 * dp); boton.setPadding(p, p, p, p); boton.setContentDescription("Campaña: enviar ficha");
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(Color.parseColor("#c2410c")); g.setStroke((int) (2 * dp), Color.WHITE); boton.setBackground(g);
            lb = new WindowManager.LayoutParams((int) (54 * dp), (int) (54 * dp), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
            lb.gravity = Gravity.TOP | Gravity.START; int w = getResources().getDisplayMetrics().widthPixels, a = getResources().getDisplayMetrics().heightPixels; lb.x = Datos.pref(this).getInt("x", w - (int) (64 * dp)); lb.y = Datos.pref(this).getInt("y", (int) (a * .62));
            boton.setOnTouchListener(new View.OnTouchListener() {
                float x0, y0; int bx, by; boolean mueve, largo; final Runnable lar = () -> { largo = true; boton.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); abre(true); };
                @Override public boolean onTouch(View v, MotionEvent e) {
                    if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); bx = lb.x; by = lb.y; mueve = largo = false; h.postDelayed(lar, 600); }
                    else if (e.getAction() == MotionEvent.ACTION_MOVE) { float dx = e.getRawX() - x0, dy = e.getRawY() - y0; if (!mueve && Math.hypot(dx, dy) > 12 * dp) { mueve = true; h.removeCallbacks(lar); } if (mueve && !largo) { lb.x = bx + (int) dx; lb.y = Math.max(0, by + (int) dy); if (visto) wm.updateViewLayout(boton, lb); } }
                    else { h.removeCallbacks(lar); if (mueve) { int ancho = getResources().getDisplayMetrics().widthPixels, alto = getResources().getDisplayMetrics().heightPixels; lb.x = Math.min(Math.max(0, lb.x), ancho - lb.width); lb.y = Math.min(lb.y, alto - lb.height); if (visto) wm.updateViewLayout(boton, lb); Datos.pref(Servicio.this).edit().putInt("x", lb.x).putInt("y", lb.y).apply(); } else if (!largo && e.getAction() == MotionEvent.ACTION_UP) abre(e.getEventTime() - e.getDownTime() >= 600); }   // por la duración del toque: con el celular lento el aviso de "oprimido" llega tarde
                    return true;
                }
            });
        }
        try { wm.addView(boton, lb); visto = true; } catch (RuntimeException e) { }
    }
    private void esconde() { if (visto) { visto = false; try { wm.removeView(boton); } catch (RuntimeException e) { } } }

    /* ---------- Panel ---------- */
    private void abre(boolean deUna) {
        Lectura l = Lectura.de(getRootInActiveWindow()); if (l != null) lec = l; if (lec == null || caja != null || enviando) return;
        if (l == null) { avisa("Abre primero el chat", 2500); return; }
        esconde(); Datos.sincronizar(this, false); String dat;
        try { JSONObject reg = Datos.contactos(this).optJSONObject(Fechas.id(lec.contacto)); dat = new JSONObject().put("items", Datos.items(this)).put("contacto", lec.contacto).put("id", Fechas.id(lec.contacto)).put("numero", Fechas.numero(lec.contacto)).put("mensajes", lec.json()).put("registro", reg == null || reg.optBoolean("del") ? JSONObject.NULL : reg).put("deUna", deUna).put("ahora", LocalDateTime.now().toString()).toString(); } catch (JSONException e) { return; }
        caja = new FrameLayout(this) { @Override public boolean dispatchKeyEvent(KeyEvent e) { if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP && panel != null) panel.evaluateJavascript("window.atras?atras():false", s -> { if (!"true".equals(s)) cierraPanel(); }); return true; } return super.dispatchKeyEvent(e); } };
        panel = Web.crear(this, this::cierraPanel); panel.setBackgroundColor(Color.TRANSPARENT); panel.addJavascriptInterface(new Puente(dat), "Panel"); caja.addView(panel); caja.setBackgroundColor(Color.argb(deUna ? 0 : 110, 0, 0, 0));
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE; p.setTitle("Campaña");
        try { wm.addView(caja, p); panel.loadUrl("https://" + Web.HOST + "/panel.html"); } catch (RuntimeException e) { caja = null; avisa("No se pudo abrir el panel", 3000); }
    }
    private void cierraPanel() { if (caja == null) return; FrameLayout c = caja; WebView w = panel; caja = null; panel = null; try { wm.removeView(c); } catch (RuntimeException e) { } w.destroy(); luego(300); }
    final class Puente {
        private final String dat; Puente(String d) { dat = d; }
        @JavascriptInterface public String datos() { return dat; }
        @JavascriptInterface public void cerrar() { h.post(Servicio.this::cierraPanel); }
        @JavascriptInterface public void plantilla(String j) { Datos.guardaPlantilla(Servicio.this, j); }
        @JavascriptInterface public void apagar() { h.post(() -> { Datos.apaga(Servicio.this, true); avisa("Botón apagado. Lo prendes en la app Campaña", 3500); }); }
        @JavascriptInterface public void registrar(String r) { h.post(() -> { try { JSONObject o = new JSONObject(r); cierraPanel(); Datos.ponContacto(Servicio.this, o); Datos.sincronizar(Servicio.this, true); avisa("Contacto registrado", 2200); } catch (JSONException e) { } }); }
        @JavascriptInterface public void enviar(String r) { h.post(() -> { try { JSONObject o = new JSONObject(r); cierraPanel(); envio = new Envio(o); envio.empieza(); } catch (JSONException e) { } }); }
    }

    /* ---------- Envío: deja el texto, las imágenes y los PDF puestos en ese chat, uno tras otro. Enviar lo toca Andrés cada vez. ---------- */
    private final class Envio {
        final JSONObject o; final String a, texto; final ArrayList<Uri> imgs = new ArrayList<>(), docs = new ArrayList<>(); final List<String> pasos = new ArrayList<>(); boolean faltan;
        int paso = -1, nImg, nDoc, fuera; long abrio, fin, tocado, volvio, click; boolean yaEstaba, okTxt, puesto, salio, escogio, avisado, tocoLista, reabrio, pidio, cerrado; String antes = "";
        Envio(JSONObject x) {
            o = x; a = x.optString("contacto"); texto = x.optString("texto").trim(); JSONArray l = x.optJSONArray("imgs"), d = x.optJSONArray("docs");
            for (int i = 0; l != null && i < l.length(); i++) { String n = l.optString(i); if (Datos.IMG.matcher(n).matches() && Datos.imagen(Servicio.this, n).exists()) imgs.add(Imagenes.uri(n)); else faltan = true; }
            for (int i = 0; d != null && i < d.length(); i++) { JSONObject y = d.optJSONObject(i); String n = y == null ? "" : y.optString("n"); if (Datos.ARC.matcher(n).matches() && Datos.imagen(Servicio.this, n).exists()) docs.add(Imagenes.uri(n, y.optString("nombre", "Documento.pdf"))); else faltan = true; }
            if (!texto.isEmpty()) pasos.add("txt"); if (!imgs.isEmpty()) pasos.add("img"); if (!docs.isEmpty()) pasos.add("doc");
        }
        void toco() { tocado = System.currentTimeMillis(); }
        void empieza() {
            enviando = true; esconde(); if (faltan) { mal("Falta un archivo en el celular. Con internet, abre Campaña y vuelve a intentar"); return; }
            h.postDelayed(() -> { Lectura l = Lectura.de(getRootInActiveWindow()); if (l == null || !l.contacto.equals(a)) { mal("El chat cambió. No puse nada"); return; } android.util.Log.i("CAMPANA", l.campo()); if (!texto.isEmpty() && l.aMedias()) { diag(getRootInActiveWindow(), l.campo()); mal("Tienes un mensaje a medio escribir en este chat. No puse nada"); return; } sigue(); }, 500);
        }
        void sigue() {
            if (++paso >= pasos.size()) { termina(); return; } Lectura l = Lectura.de(getRootInActiveWindow()); if (paso > 0 && (l == null || !l.contacto.equals(a))) { termina(); return; } antes = l == null ? "" : l.firma(); tocado = volvio = click = 0; salio = escogio = avisado = tocoLista = reabrio = pidio = false; fuera = 0;
            String p = pasos.get(paso); if (p.equals("txt")) escribe(); else comparte(p.equals("img") ? imgs : docs, p.equals("img") ? "image/jpeg" : "application/pdf");
        }
        String cuantos() { return pasos.size() > 1 ? (paso + 1) + " de " + pasos.size() + ". " : ""; }
        void comparte(ArrayList<Uri> l, String tipo) {
            Intent i = new Intent(l.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE).setType(tipo).setPackage(WA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (l.size() == 1) i.putExtra(Intent.EXTRA_STREAM, l.get(0)); else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, l);
            ClipData c = ClipData.newRawUri("Ficha", l.get(0)); for (int k = 1; k < l.size(); k++) c.addItem(new ClipData.Item(l.get(k))); i.setClipData(c);
            String n = Fechas.numero(a); if (!n.isEmpty()) i.putExtra("jid", n + "@s.whatsapp.net");
            try { startActivity(i); } catch (RuntimeException e) { mal("WhatsApp no recibió los archivos"); return; }
            abrio = System.currentTimeMillis(); fin = abrio + 240000; h.postDelayed(this::mira, 700);
        }
        boolean img() { return pasos.get(paso).equals("img"); }
        void mira() {
            if (cerrado) return; long t = System.currentTimeMillis(); AccessibilityNodeInfo r = getRootInActiveWindow();
            if (t > fin) { termina(); return; }
            if (r != null && WA.contentEquals(String.valueOf(r.getPackageName()))) {
                Lectura l = Lectura.de(r); fuera = 0;
                if (l == null) {
                    salio = true; volvio = 0; List<AccessibilityNodeInfo> fil = Lectura.todos(r, "contactpicker_row_name"); AccessibilityNodeInfo e = Lectura.envio(r);
                    if (!fil.isEmpty() && !escogio) {   // sin número a la vista, WhatsApp pregunta a quién: se escoge el mismo chat
                        List<AccessibilityNodeInfo> s = new ArrayList<>(); for (AccessibilityNodeInfo f : fil) if (Lectura.txt(f).equals(a)) s.add(f);
                        if (s.size() == 1 && toca(s.get(0))) { escogio = true; click = t; } else if (!avisado) { avisado = true; avisa(s.isEmpty() ? "Escoge a " + a + " en la lista" : "Hay más de uno con ese nombre. Escoge a " + a, 5000); }
                    } else if (!fil.isEmpty() && escogio && !tocoLista && img() && e != null && e.isEnabled() && t - click > 900) { tocoLista = toca(e); }   // con fotos la flecha solo lleva a la vista previa; con PDF puede enviar, así que esa la toca él
                    else if (!pidio && e != null && (fil.isEmpty() || !img())) { pidio = true; tocado = 0; avisa(cuantos() + "Toca Enviar", 1800); }
                    else if (tocado > 0 && e == null && !reabrio && t - tocado > 5000 && !Fechas.numero(a).isEmpty()) { reabrio = true; try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=" + Fechas.numero(a))).setPackage(WA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException x) { } }
                } else if (!salio) { if (t - abrio > 6000) { int x = Xiaomi.ventanas(Servicio.this); diag(r, "WhatsApp no abrió los archivos, permiso de Xiaomi " + x); mal(x == 0 ? "Xiaomi no dejó abrir las imágenes. Abre Campaña y toca Permitir" : "WhatsApp no abrió los archivos"); return; } }
                else if (!l.contacto.equals(a)) { if (volvio == 0) volvio = t; if (t - volvio > 2500) { mal("Quedó abierto otro chat. Revisa a quién le llegaron los archivos"); return; } }
                else if (volvio == 0) volvio = t;
                else if (t - volvio > 1000) { String f = l.firma(); if (tocado > 0 || !f.equals(antes) && f.endsWith("yo")) { if (img()) nImg = imgs.size(); else nDoc = docs.size(); } else diag(r, "volvió al chat sin ver el envío"); sigue(); return; }
            } else if (r != null && ++fuera > 170) { termina(); return; }   // se fue a otra app un minuto
            h.postDelayed(this::mira, 350);
        }
        void escribe() {
            Lectura l = Lectura.de(getRootInActiveWindow()); if (l == null || !l.contacto.equals(a) || l.aMedias()) { mal("No puse el texto: el chat cambió"); return; }
            Bundle b = new Bundle(); b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, texto);
            if (!l.campo.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)) { l.campo.performAction(AccessibilityNodeInfo.ACTION_FOCUS); copia(); if (!l.campo.performAction(AccessibilityNodeInfo.ACTION_PASTE)) { diag(getRootInActiveWindow(), "no deja escribir el texto"); mal("WhatsApp no dejó poner el texto"); return; } }
            puesto = true; yaEstaba = l.salio(texto); avisa(cuantos() + "Texto puesto. Toca Enviar", 2200); fin = System.currentTimeMillis() + 300000; h.postDelayed(this::espera, 700);
        }
        /** Espera a que él toque Enviar. Si lo corrige antes, también vale; si lo borra o se va, no se anota. */
        void espera() {
            if (cerrado) return; long t = System.currentTimeMillis(); if (t > fin) { termina(); return; } AccessibilityNodeInfo r = getRootInActiveWindow(); Lectura l = Lectura.de(r);
            if (l == null || !l.contacto.equals(a)) { if (r != null && ++fuera > 12) { okTxt = tocado > 0; termina(); return; } }   // se fue del chat: no se abre nada más
            else if (!l.aMedias()) { if (volvio == 0) volvio = t; String f = l.firma(); if (tocado > 0 || !f.equals(antes) && f.endsWith("yo") || !yaEstaba && l.salio(texto)) { okTxt = true; h.postDelayed(this::sigue, 900); return; } if (t - volvio > 2500) { if (pasos.size() > 1) avisa("No enviaste el texto. Paré ahí", 3000); termina(); return; } }
            else { volvio = 0; fuera = 0; }
            h.postDelayed(this::espera, 350);
        }
        void copia() { ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Ficha", texto)); }
        boolean toca(AccessibilityNodeInfo n) { for (int i = 0; n != null && i < 6; i++, n = n.getParent()) if (n.isClickable()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK); return false; }
        void mal(String m) { boolean c = !texto.isEmpty() && !puesto; if (c) copia(); termina(); avisa(m + (c ? ". Dejé el texto copiado" : ""), 7000); }
        void anota() {
            if (nImg + nDoc == 0 && !okTxt) return; boolean todo = nImg == imgs.size() && nDoc == docs.size() && (okTxt || texto.isEmpty());
            try { JSONObject r = o.getJSONObject("registro"); LocalDateTime n = LocalDateTime.now(); JSONArray e = r.optJSONArray("envios"); if (e == null) r.put("envios", e = new JSONArray());
                e.put(new JSONObject().put("fecha", n.toLocalDate().toString()).put("hora", n.toLocalTime().toString().substring(0, 5)).put("contenido", o.optJSONArray("contenido")).put("imagenes", nImg).put("docs", nDoc > 0 ? Datos.nombres(o.optJSONArray("docs")) : new JSONArray()).put("links", okTxt && o.optJSONArray("links") != null ? o.optJSONArray("links") : new JSONArray()).put("texto", okTxt).put("mensaje", okTxt ? texto : "").put("prod", r.optString("prod")).put("estado", todo ? "completo" : "parcial"));
                Datos.seguimiento(Servicio.this, r); Datos.ponContacto(Servicio.this, r); Datos.sincronizar(Servicio.this, true); android.util.Log.i("CAMPANA", "Anotado: " + nImg + " imagenes, " + nDoc + " pdf, texto " + okTxt); if (todo) avisa("Enviado y anotado", 1500); } catch (JSONException x) { }
        }
        void termina() { if (cerrado) return; cerrado = true; anota(); envio = null; enviando = false; luego(500); }
    }

    /* ---------- Respuesta posterior: solo de contactos ya registrados, cuando Andrés abre el chat ---------- */
    private String antes = "";
    private void anotaRespuestas(Lectura l) {
        String id = Fechas.id(l.contacto), firma = id + l.msj.size() + (l.msj.isEmpty() ? "" : l.msj.get(l.msj.size() - 1).texto + l.msj.get(l.msj.size() - 1).hora); if (firma.equals(antes)) return; antes = firma;
        try {
            JSONObject r = Datos.contactos(this).optJSONObject(id); if (r == null) { registraSolo(l, id); return; } if (r.optBoolean("del")) return;
            LocalDateTime desde = Fechas.junta(r.optString("regFecha"), r.optString("regHora")); JSONArray ini = r.optJSONArray("iniciales"), res = r.optJSONArray("respuestas"); if (res == null) r.put("respuestas", res = new JSONArray()); boolean mio = false, nuevo = false;
            for (Lectura.Msj m : l.msj) { if (m.mio) { mio = true; continue; } if (esta(ini, m) || esta(res, m)) continue; LocalDateTime f = Fechas.junta(m.fecha, m.hora);
                if (f != null && desde != null ? !f.isBefore(desde) : mio) { res.put(new JSONObject().put("fecha", m.fecha).put("hora", m.hora).put("texto", m.texto)); nuevo = true; } }
            if (nuevo) { if (r.optBoolean("seguirAuto")) { r.remove("seguir"); r.remove("seguirAuto"); } Datos.ponContacto(this, r); Datos.sincronizar(this, false); }
        } catch (JSONException e) { }
    }
    /* ---------- Registro solo: al abrir el chat de alguien que nombra un producto o viene de un post. Los demás chats no se guardan. ---------- */
    private static String norm(String s) { return Fechas.plano(s).replaceAll("[^a-z0-9$]+", " ").trim(); }
    private static JSONObject cual(JSONObject items, String tipo, String dice) {
        JSONObject mejor = null; int n = 0; boolean empate = false;
        for (java.util.Iterator<String> k = items.keys(); k.hasNext(); ) { String id = k.next(); JSONObject x = items.optJSONObject(id); if (x == null || x.optBoolean("del") || !tipo.equals(x.optString("tipo"))) continue; int m = 0;
            for (String c : (x.optString("claves") + "," + x.optString("nombre")).split("[,\n]")) { c = norm(c); if (c.length() > 1 && ((" " + dice + " ").contains(" " + c + " ") || c.length() > 3 && ((" " + dice + " ").contains(" " + c + "s ") || (" " + dice + " ").contains(" " + c + "es ")))) m = Math.max(m, c.length()); }
            if (m > n) { n = m; empate = false; try { mejor = new JSONObject(x.toString()).put("id", id); } catch (JSONException e) { } } else if (m > 0 && m == n) empate = true; }
        return empate ? null : mejor;
    }
    private void registraSolo(Lectura l, String id) throws JSONException {
        StringBuilder b = new StringBuilder(); int mio = -1; for (int i = 0; i < l.msj.size(); i++) { Lectura.Msj m = l.msj.get(i); if (m.mio) { if (mio < 0) mio = i; } else b.append(m.texto).append(' ').append(m.extra).append(' '); }
        String dice = norm(b.toString()); if (dice.isEmpty()) return; JSONObject it = Datos.items(this), post = cual(it, "post", dice), prod = cual(it, "producto", dice); if (post == null && prod == null) return;
        if (prod == null) { JSONObject x = it.optJSONObject(post.optString("prod")); if (x != null) prod = new JSONObject(x.toString()).put("id", post.optString("prod")); }
        if (post == null && prod != null) { int n = 0; for (java.util.Iterator<String> k = it.keys(); k.hasNext(); ) { String i = k.next(); JSONObject x = it.optJSONObject(i); if (x != null && "post".equals(x.optString("tipo")) && !x.optBoolean("del") && prod.optString("id").equals(x.optString("prod"))) { n++; post = new JSONObject(x.toString()).put("id", i); } } if (n != 1) post = null; }
        JSONArray ini = new JSONArray(), res = new JSONArray(); StringBuilder men = new StringBuilder(); String anuncio = ""; Lectura.Msj p = null; boolean antesDe = false; for (int i = 0; i < l.msj.size(); i++) if (!l.msj.get(i).mio && (mio < 0 || i < mio)) antesDe = true;
        for (int i = 0; i < l.msj.size(); i++) { Lectura.Msj m = l.msj.get(i); if (m.mio) continue; if (p == null) p = m; if (anuncio.isEmpty()) anuncio = m.extra; JSONObject j = new JSONObject().put("fecha", m.fecha).put("hora", m.hora).put("texto", m.texto);
            if (mio < 0 || i < mio || !antesDe) { ini.put(j); men.append(men.length() == 0 ? "" : "\n").append(m.texto); } else res.put(j); }
        LocalDateTime a = LocalDateTime.now(); String hoy = a.toLocalDate().toString(), hora = a.toLocalTime().toString().substring(0, 5);
        Datos.ponContacto(this, new JSONObject().put("id", id).put("contacto", l.contacto).put("numero", Fechas.numero(l.contacto)).put("regFecha", hoy).put("regHora", hora).put("fecha", p.fecha.isEmpty() ? hoy : p.fecha).put("hora", p.hora.isEmpty() ? hora : p.hora).put("mensaje", men.toString()).put("anuncio", anuncio).put("iniciales", ini).put("respuestas", res).put("estado", "nuevo")
            .put("prod", prod == null ? "" : prod.optString("id")).put("producto", prod == null ? "" : prod.optString("nombre")).put("post", post == null ? "" : post.optString("id")).put("postNombre", post == null ? "" : post.optString("nombre")).put("solo", true));
        Datos.sincronizar(this, true);
    }
    private static boolean esta(JSONArray a, Lectura.Msj m) { for (int i = 0; a != null && i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (x != null && x.optString("texto").equals(m.texto) && x.optString("hora").equals(m.hora) && (m.fecha.isEmpty() || x.optString("fecha").isEmpty() || x.optString("fecha").equals(m.fecha))) return true; } return false; }

    /* ---------- Avisos ---------- */
    private final Runnable quita = this::quitaLetrero;
    private void avisa(String t, int ms) {
        android.util.Log.i("CAMPANA", t.replace(" a " + (lec == null ? "" : lec.contacto), ""));   // sin nombres ni números
        h.removeCallbacks(quita);
        if (letrero == null) { letrero = new TextView(this); letrero.setTextColor(Color.WHITE); letrero.setTextSize(16); int p = (int) (14 * dp); letrero.setPadding(p, p, p, p); GradientDrawable g = new GradientDrawable(); g.setCornerRadius(8 * dp); g.setColor(Color.parseColor("#1d1b18")); letrero.setBackground(g);
            WindowManager.LayoutParams p2 = new WindowManager.LayoutParams(-1, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT); p2.gravity = Gravity.TOP; p2.y = (int) (70 * dp); p2.horizontalMargin = .04f; try { wm.addView(letrero, p2); } catch (RuntimeException e) { letrero = null; return; } }
        letrero.setText(t); if (ms > 0) h.postDelayed(quita, ms);
    }
    private void quitaLetrero() { if (letrero != null) { try { wm.removeView(letrero); } catch (RuntimeException e) { } letrero = null; } }
}
