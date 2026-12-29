package co.handeress.campana;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Lo que se ve en el chat abierto. Si WhatsApp cambia los nombres internos, aquí se ajusta. */
final class Lectura {
    static final String ID = Servicio.WA + ":id/";
    static final class Msj { String texto = "", extra = "", hora = "", fecha = ""; boolean mio; int y; }
    String contacto = ""; AccessibilityNodeInfo campo; private AccessibilityNodeInfo raiz, env; private boolean buscado; final List<Msj> msj = new ArrayList<>();

    static List<AccessibilityNodeInfo> todos(AccessibilityNodeInfo r, String id) { List<AccessibilityNodeInfo> l = r == null ? null : r.findAccessibilityNodeInfosByViewId(ID + id); return l == null ? new ArrayList<>() : l; }
    static AccessibilityNodeInfo uno(AccessibilityNodeInfo r, String id) { for (AccessibilityNodeInfo n : todos(r, id)) if (n.isVisibleToUser()) return n; return null; }
    static String txt(AccessibilityNodeInfo n) { CharSequence s = n == null ? null : n.getText(); return s == null ? "" : s.toString().trim(); }
    private static int arriba(AccessibilityNodeInfo n) { Rect r = new Rect(); n.getBoundsInScreen(r); return r.top; }

    static Lectura de(AccessibilityNodeInfo raiz) {
        if (raiz == null || !Servicio.WA.contentEquals(raiz.getPackageName() == null ? "" : raiz.getPackageName())) return null;
        AccessibilityNodeInfo t = uno(raiz, "conversation_contact_name"), c = uno(raiz, "entry"); if (t == null || c == null || txt(t).isEmpty()) return null;
        Lectura l = new Lectura(); l.contacto = txt(t); l.campo = c; l.raiz = raiz;
        for (AccessibilityNodeInfo n : todos(raiz, "message_text")) {
            Msj m = new Msj(); m.texto = txt(n); if (m.texto.isEmpty()) continue; m.y = arriba(n); AccessibilityNodeInfo f = fila(n);
            m.mio = !todos(f, "status").isEmpty(); List<AccessibilityNodeInfo> d = todos(f, "date"); if (!d.isEmpty()) m.hora = Fechas.hora(txt(d.get(d.size() - 1)));
            if (!m.mio) { StringBuilder b = new StringBuilder(); otros(f, b, 0); m.extra = b.length() > 300 ? b.substring(0, 300) : b.toString(); }
            int i = l.msj.size(); while (i > 0 && l.msj.get(i - 1).y > m.y) i--; l.msj.add(i, m);
        }
        List<AccessibilityNodeInfo> dias = todos(raiz, "conversation_row_date_divider");
        for (Msj m : l.msj) { int mejor = Integer.MIN_VALUE; for (AccessibilityNodeInfo n : dias) { int y = arriba(n); if (y <= m.y && y > mejor) { String f = Fechas.dia(txt(n), LocalDate.now()); if (!f.isEmpty()) { mejor = y; m.fecha = f; } } } }
        return l;
    }
    /** El renglón completo del mensaje: sube hasta el que está directo en la lista. */
    private static AccessibilityNodeInfo fila(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo a = n;
        for (int i = 0; i < 14; i++) { AccessibilityNodeInfo p = a.getParent(); if (p == null) return a; String c = String.valueOf(p.getClassName()); if (c.endsWith("ListView") || c.endsWith("RecyclerView") || "android:id/list".equals(p.getViewIdResourceName())) return a; a = p; }
        return n;
    }
    /** Texto del anuncio que WhatsApp pone encima del primer mensaje: sirve para saber de qué post viene. */
    private static void otros(AccessibilityNodeInfo n, StringBuilder b, int p) {
        if (n == null || p > 14) return; String id = String.valueOf(n.getViewIdResourceName());
        if (!id.endsWith("/message_text") && !id.endsWith("/date")) { String t = txt(n); if (!t.isEmpty()) b.append(b.length() == 0 ? "" : " · ").append(t); }
        for (int i = 0; i < n.getChildCount(); i++) otros(n.getChild(i), b, p + 1);
    }
    /** ¿Hay algo escrito? WhatsApp entrega la palabra gris del campo vacío ("Mensaje") como si fuera texto, sin avisar que es de muestra. */
    boolean aMedias() {
        String t = limpio(campo.getText()), pista = limpio(campo.getHintText()); if (t.isEmpty() || campo.isShowingHintText() || t.equals(pista)) return false;
        if (t.toLowerCase().matches("(escribe un |escribir |type a |nuevo )?(mensaje|message)[ .…]*")) return false;
        return enviar() != null || !micro(raiz);   // vacío: WhatsApp muestra el micrófono en vez de Enviar
    }
    /** ¿Ya está en el chat, de parte de Andrés, el texto que se puso? */
    boolean salio(String t) { String a = limpio(t).replaceAll("\\s+", " "); a = a.substring(0, Math.min(40, a.length())); for (Msj m : msj) if (m.mio && limpio(m.texto).replaceAll("\\s+", " ").startsWith(a)) return true; return false; }
    /** Cómo se ve el final del chat: si cambia y lo último es de Andrés, el envío salió. */
    String firma() { List<AccessibilityNodeInfo> d = todos(raiz, "date"), s = todos(raiz, "status"); String h = ""; int y = -1, m = -1; for (AccessibilityNodeInfo n : d) if (arriba(n) >= y) { y = arriba(n); h = txt(n); } for (AccessibilityNodeInfo n : s) m = Math.max(m, arriba(n)); return d.size() + "|" + s.size() + "|" + h + "|" + (msj.isEmpty() ? "" : msj.get(msj.size() - 1).texto.hashCode()) + "|" + (m >= y - 60 && m >= 0 ? "yo" : "el"); }
    static boolean esEnvio(AccessibilityEvent e) { AccessibilityNodeInfo n = e.getSource(); if (n != null && ((ID + "send").equals(n.getViewIdResourceName()) || dice(n, ENVIAR))) return true; return limpio(e.getContentDescription()).toLowerCase().matches(ENVIAR); }
    /** Se busca solo al enviar: recorrer la pantalla cada segundo la pondría lenta. */
    AccessibilityNodeInfo enviar() { if (!buscado) { buscado = true; env = envio(raiz); } return env; }
    String campo() { return "campo: largo " + limpio(campo.getText()).length() + ", pista " + limpio(campo.getHintText()).length() + (campo.isShowingHintText() ? " a la vista" : "") + ", enviar " + (enviar() != null) + ", micrófono " + micro(raiz) + ", escrito " + aMedias(); }
    private static String limpio(CharSequence s) { return s == null ? "" : s.toString().replaceAll("[\\u200b-\\u200f\\u202a-\\u202e\\u2060\\ufeff\\u00a0]", " ").trim(); }
    /** El botón de enviar: por su nombre interno o, si WhatsApp lo cambió, por como se anuncia. */
    static AccessibilityNodeInfo envio(AccessibilityNodeInfo r) { AccessibilityNodeInfo n = uno(r, "send"); return n != null && !dice(n, VOZ) ? n : busca(r, ENVIAR, 0); }
    private static boolean micro(AccessibilityNodeInfo r) { return uno(r, "voice_note_btn") != null || busca(r, VOZ, 0) != null; }
    private static final String ENVIAR = "enviar|send", VOZ = ".*(mensaje de voz|voice message|nota de voz|voice note).*";
    private static boolean dice(AccessibilityNodeInfo n, String que) { return limpio(n.getContentDescription()).toLowerCase().matches(que); }
    private static AccessibilityNodeInfo busca(AccessibilityNodeInfo n, String que, int p) {
        if (n == null || p > 40) return null; String c = String.valueOf(n.getClassName()); if (c.endsWith("ListView") || c.endsWith("RecyclerView") || "android:id/list".equals(n.getViewIdResourceName())) return null;   // nunca dentro de los mensajes
        if (n.isVisibleToUser() && (dice(n, que) || que.equals(ENVIAR) && n.isClickable() && limpio(n.getText()).toLowerCase().matches(que))) return n;
        for (int i = 0; i < n.getChildCount(); i++) { AccessibilityNodeInfo x = busca(n.getChild(i), que, p + 1); if (x != null) return x; } return null;
    }
    JSONArray json() throws JSONException {
        JSONArray a = new JSONArray(); for (Msj m : msj) a.put(new JSONObject().put("mio", m.mio).put("texto", m.texto).put("extra", m.extra).put("fecha", m.fecha).put("hora", m.hora)); return a;
    }
    /** Para arreglar la app si WhatsApp cambia: solo nombres internos y tipos, nunca lo que dice el chat. */
    static String esqueleto(AccessibilityNodeInfo r) { StringBuilder b = new StringBuilder(); esq(r, b, 0); return b.toString(); }
    private static void esq(AccessibilityNodeInfo n, StringBuilder b, int p) {
        if (n == null || p > 25 || b.length() > 14000) return; String id = n.getViewIdResourceName(), c = String.valueOf(n.getClassName());
        if (id != null || n.isClickable()) b.append(p).append(' ').append(id == null ? "(sin nombre)" : id.replace(ID, "")).append(dice(n, ENVIAR) ? " =enviar" : dice(n, VOZ) ? " =voz" : "").append(' ').append(c.substring(c.lastIndexOf('.') + 1)).append(n.isClickable() ? " toca" : "").append('\n');
        for (int i = 0; i < n.getChildCount(); i++) esq(n.getChild(i), b, p + 1);
    }
}
