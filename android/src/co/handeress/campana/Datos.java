package co.handeress.campana;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Lo guardado en el celular y su copia en GitHub (Bitacora-datos/campana). El celular escribe SOLO campana/registros/<equipo>.json. */
final class Datos {
    static final String WA = "com.whatsapp.w4b";
    static final Pattern IMG = Pattern.compile("[0-9a-f]{16,64}\\.jpg"), ARC = Pattern.compile("[0-9a-f]{16,64}\\.(jpg|pdf)");
    private static final String API = "https://api.github.com/repos/handeress/Bitacora-datos/contents/";
    static final ExecutorService HILO = Executors.newSingleThreadExecutor();
    static volatile String error = "";
    private static volatile long ultimo = 0;

    static SharedPreferences pref(Context c) { return c.getSharedPreferences("campana", Context.MODE_PRIVATE); }
    static String equipo(Context c) {
        String e = pref(c).getString("equipo", "");
        if (e.isEmpty()) { e = "cel-" + UUID.randomUUID().toString().substring(0, 6); pref(c).edit().putString("equipo", e).apply(); }
        return e;
    }
    static File imagen(Context c, String n) { File d = new File(c.getFilesDir(), "imagenes"); d.mkdirs(); return new File(d, n); }

    static byte[] todo(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream o = new ByteArrayOutputStream()) { byte[] b = new byte[16384]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); return o.toByteArray(); }
    }
    static synchronized JSONObject leer(Context c, String n) {
        File f = new File(c.getFilesDir(), n); if (!f.exists()) return new JSONObject();
        try { return new JSONObject(new String(todo(new FileInputStream(f)), StandardCharsets.UTF_8)); } catch (Exception e) { return new JSONObject(); }
    }
    /** Escribe aparte y cambia el nombre: si el celular se apaga a la mitad, queda lo anterior. */
    static void escribir(File f, byte[] b) throws IOException {
        File t = new File(f.getPath() + ".tmp"); try (FileOutputStream o = new FileOutputStream(t)) { o.write(b); o.getFD().sync(); }
        if (!t.renameTo(f)) throw new IOException("No se pudo guardar");
    }
    static synchronized void guardar(Context c, String n, JSONObject o) {
        if (!n.equals("registros.json")) visto = 0;
        try { escribir(new File(c.getFilesDir(), n), o.toString().getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { error = "El celular no dejó guardar"; }
    }

    /** Las fichas vienen dentro del APK (assets/semilla): la app sirve recién instalada, sin llave ni internet. */
    static synchronized void sembrar(Context c) {
        try {
            long v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime; if (pref(c).getLong("sembrado", 0) == v) return;
            String[] l = c.getAssets().list("semilla");
            for (String n : l) { byte[] b = todo(c.getAssets().open("semilla/" + n)); if (ARC.matcher(n).matches()) { if (!imagen(c, n).exists()) escribir(imagen(c, n), b); } else if (n.equals("items.json")) escribir(new File(c.getFilesDir(), "claude.json"), b); }
            pref(c).edit().putLong("sembrado", v).commit();
        } catch (Exception e) { error = "No se pudieron cargar las fichas"; }
    }
    /** Fichas: lo que edita Andrés y lo que carga Claude, ítem por ítem, gana el cambio más nuevo. */
    static JSONObject items(Context c) {
        JSONObject r = new JSONObject();
        for (String n : new String[]{"claude.json", "datos.json"}) {
            JSONObject x = leer(c, n).optJSONObject("items"); if (x == null) continue;
            for (Iterator<String> k = x.keys(); k.hasNext(); ) { String i = k.next(); JSONObject a = x.optJSONObject(i), b = r.optJSONObject(i);
                try { if (a != null && (b == null || a.optLong("t") >= b.optLong("t"))) r.put(i, a); } catch (JSONException e) { } }
        }
        return r;
    }
    /** Suma lo que llega a lo que hay: nunca pisa una ficha más nueva. */
    static synchronized void unirFichas(Context c, JSONObject n) throws JSONException {
        JSONObject x = leer(c, "datos.json").optJSONObject("items"), y = n.getJSONObject("items"); if (x == null) x = new JSONObject();
        for (Iterator<String> k = y.keys(); k.hasNext(); ) { String i = k.next(); JSONObject a = y.optJSONObject(i), b = x.optJSONObject(i); if (a != null && (b == null || a.optLong("t") >= b.optLong("t"))) x.put(i, a); }
        guardar(c, "datos.json", new JSONObject().put("items", x));
    }
    /** Lo editado en el panel sobre el chat, para todos los envíos de ahí en adelante. */
    static void guardaPlantilla(Context c, String j) { try { JSONObject o = new JSONObject(j); if (o.has("items")) unirFichas(c, o); } catch (JSONException e) { error = "No se pudo guardar la plantilla"; } }
    static JSONArray nombres(JSONArray d) { JSONArray r = new JSONArray(); for (int i = 0; d != null && i < d.length(); i++) r.put(d.optJSONObject(i) == null ? "" : d.optJSONObject(i).optString("nombre")); return r; }
    /** Después de enviar: si no responde en unos días, sale en Por seguir. La fecha que puso Andrés no se toca. */
    static void seguimiento(Context c, JSONObject r) throws JSONException { int n = dias(c); String e = r.optString("estado"); if (n < 1 || e.equals("vendido") || e.equals("no interesado") || !r.optString("seguir").isEmpty() && !r.optBoolean("seguirAuto")) return; r.put("seguir", java.time.LocalDate.now().plusDays(n).toString()).put("seguirAuto", true); }
    static boolean apagado(Context c) { return !porque(c).isEmpty(); }
    private static volatile long visto; private static volatile String dijo = "";
    /** "" = prendido · "mano" = lo apagó Andrés · "campana" = ninguna campaña está corriendo hoy. Una campaña sin fechas cuenta como corriendo. */
    static String porque(Context c) {
        if (pref(c).getBoolean("apagado", false)) return "mano"; long t = System.currentTimeMillis(); if (t - visto < 60000) return dijo;
        String hoy = java.time.LocalDate.now().toString(); boolean hay = false, corre = false; JSONObject x = items(c);
        for (Iterator<String> k = x.keys(); k.hasNext(); ) { JSONObject a = x.optJSONObject(k.next()); if (a == null || a.optBoolean("del") || !"camp".equals(a.optString("tipo"))) continue; hay = true; String d = a.optString("desde"), h = a.optString("hasta"); if ((d.isEmpty() || hoy.compareTo(d) >= 0) && (h.isEmpty() || hoy.compareTo(h) <= 0)) corre = true; }
        if (corre && pref(c).getBoolean("igual", false)) pref(c).edit().remove("igual").apply();   // empezó una campaña: se vuelve a apagar solo cuando termine
        dijo = hay && !corre && !pref(c).getBoolean("igual", false) ? "campana" : ""; visto = t; return dijo;
    }
    /** Prenderlo a mano sin campaña corriendo también vale: queda así hasta que empiece una. */
    static void apaga(Context c, boolean si) { pref(c).edit().putBoolean("apagado", si).putBoolean("igual", false).commit(); visto = 0; if (!si && porque(c).equals("campana")) { pref(c).edit().putBoolean("igual", true).commit(); visto = 0; } Servicio.cambio(); Aviso.poner(c); }
    /** Días sin respuesta para recordar el seguimiento; 0 = no recordar. */
    static int dias(Context c) { JSONObject x = items(c).optJSONObject("cfg"); return x == null ? 2 : x.optInt("dias", 2); }
    static JSONObject contactos(Context c) { JSONObject x = leer(c, "registros.json").optJSONObject("contactos"); return x == null ? new JSONObject() : x; }
    static synchronized void ponContacto(Context c, JSONObject r) {
        try { JSONObject x = contactos(c); r.put("t", System.currentTimeMillis()); x.put(r.getString("id"), r); guardaContactos(c, x); } catch (JSONException e) { error = "Registro dañado"; }
    }
    private static void guardaContactos(Context c, JSONObject x) throws JSONException {
        guardar(c, "registros.json", new JSONObject().put("equipo", equipo(c)).put("contactos", x)); pref(c).edit().putLong("sucio", System.currentTimeMillis()).commit();
    }

    /* ---------- GitHub ---------- */
    private static final class Mal extends IOException { final int n; Mal(int n) { super(n == 401 ? "La llave no sirve o venció" : n == 403 || n == 404 ? "La llave no tiene permiso sobre los datos" : "GitHub respondió " + n); this.n = n; } }
    private static byte[] pide(Context c, String metodo, String ruta, String cuerpo, boolean crudo) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(API + ruta + (cuerpo == null ? "?_=" + System.currentTimeMillis() : "")).openConnection();
        try {
            h.setRequestMethod(metodo); h.setConnectTimeout(15000); h.setReadTimeout(30000); h.setUseCaches(false);
            h.setRequestProperty("Authorization", "Bearer " + pref(c).getString("llave", "")); h.setRequestProperty("User-Agent", "Campana");
            h.setRequestProperty("Accept", crudo ? "application/vnd.github.raw+json" : "application/vnd.github+json"); h.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            if (cuerpo != null) { h.setDoOutput(true); h.getOutputStream().write(cuerpo.getBytes(StandardCharsets.UTF_8)); }
            int n = h.getResponseCode(); if (n >= 300) throw new Mal(n); return todo(h.getInputStream());
        } finally { h.disconnect(); }
    }
    static void sincronizar(Context c, boolean ya) {
        if (!ya && System.currentTimeMillis() - ultimo < 120000 && pref(c).getLong("sucio", 0) == 0) return;
        if (pref(c).getString("llave", "").isEmpty()) return;   // sin llave todo queda en el celular
        HILO.execute(() -> {
            try { traer(c); subir(c); ultimo = System.currentTimeMillis(); pref(c).edit().putLong("ultimo", ultimo).apply(); error = ""; }
            catch (Mal e) { error = e.getMessage(); } catch (Exception e) { error = "Sin señal"; } });
    }
    private static void traer(Context c) throws Exception {
        for (String[] p : new String[][]{{"campana/app/datos.json", "datos.json"}, {"campana/claude/items.json", "claude.json"}})
            try { JSONObject n = new JSONObject(new String(pide(c, "GET", p[0], null, true), StandardCharsets.UTF_8)); if (n.has("items")) { if (p[1].equals("datos.json")) unirFichas(c, n); else guardar(c, p[1], n); } } catch (Mal e) { if (e.n != 404) throw e; }
        JSONObject x = items(c);
        for (Iterator<String> k = x.keys(); k.hasNext(); ) { JSONObject b = x.optJSONObject(k.next()); if (b == null || b.optBoolean("del")) continue; java.util.ArrayList<String> l = new java.util.ArrayList<>(); JSONArray g = b.optJSONArray("imgs"), d = b.optJSONArray("docs"); for (int i = 0; g != null && i < g.length(); i++) l.add(g.getString(i)); for (int i = 0; d != null && i < d.length(); i++) l.add(d.getJSONObject(i).optString("n"));
            for (String n : l) { if (!ARC.matcher(n).matches() || imagen(c, n).exists()) continue;
                try { escribir(imagen(c, n), pide(c, "GET", (n.endsWith(".pdf") ? "campana/documentos/" : "campana/imagenes/") + n, null, true)); } catch (Mal e) { if (e.n != 404) throw e; } } }
        // Celular nuevo o app reinstalada: recoge los contactos ya registrados.
        if (!pref(c).getBoolean("recogio", false)) {
            try { JSONArray l = new JSONArray(new String(pide(c, "GET", "campana/registros", null, false), StandardCharsets.UTF_8));
                for (int i = 0; i < l.length(); i++) { JSONObject y = new JSONObject(new String(pide(c, "GET", l.getJSONObject(i).getString("path"), null, true), StandardCharsets.UTF_8)).optJSONObject("contactos");
                    synchronized (Datos.class) { JSONObject m = contactos(c); if (y != null) for (Iterator<String> k = y.keys(); k.hasNext(); ) { String id = k.next(); if (!m.has(id) || y.getJSONObject(id).optLong("t") > m.getJSONObject(id).optLong("t")) m.put(id, y.get(id)); } guardaContactos(c, m); } }
            } catch (Mal e) { if (e.n != 404) throw e; }
            pref(c).edit().putBoolean("recogio", true).commit();
        }
    }
    private static void subir(Context c) throws Exception {
        long s = pref(c).getLong("sucio", 0); if (s == 0) return;
        String ruta = "campana/registros/" + equipo(c) + ".json", b = Base64.encodeToString(leer(c, "registros.json").toString(1).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        for (int i = 0; ; i++) {
            JSONObject q = new JSONObject().put("message", "Campaña: contactos").put("content", b);
            try { q.put("sha", new JSONObject(new String(pide(c, "GET", ruta, null, false), StandardCharsets.UTF_8)).getString("sha")); } catch (Mal e) { if (e.n != 404) throw e; }
            try { pide(c, "PUT", ruta, q.toString(), false); break; } catch (Mal e) { if ((e.n != 409 && e.n != 422) || i > 3) throw e; Thread.sleep(1500L * (i + 1)); }
        }
        synchronized (Datos.class) { if (pref(c).getLong("sucio", 0) == s) pref(c).edit().putLong("sucio", 0).commit(); }
    }
}
