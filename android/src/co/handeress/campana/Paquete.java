package co.handeress.campana;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONObject;

/** Cambios de pantallas y fichas sin pasar por el PC: un ZIP firmado con la misma llave del APK. Lo que no traiga esa firma no entra. */
final class Paquete {
    private Paquete() { }
    private static File dir(Context c) { return new File(c.getFilesDir(), "web"); }
    private static PackageInfo info(Context c, int q) throws PackageManager.NameNotFoundException { return c.getPackageManager().getPackageInfo(c.getPackageName(), q); }
    private static int compara(String a, String b) { String[] x = a.split("\\."), y = b.split("\\."); for (int i = 0; i < Math.max(x.length, y.length); i++) { int m = i < x.length ? Integer.parseInt(x[i]) : 0, n = i < y.length ? Integer.parseInt(y[i]) : 0; if (m != n) return m - n; } return 0; }
    /** La del ZIP solo manda si es más nueva que la del APK. */
    static InputStream abre(Context c, String n) throws IOException {
        try { String v = Datos.pref(c).getString("web", ""); File f = new File(dir(c), n); if (!v.isEmpty() && f.exists() && compara(v, info(c, 0).versionName) > 0) return new FileInputStream(f); } catch (Exception e) { /* se usa la del APK */ }
        return c.getAssets().open(n);
    }
    static boolean es(byte[] zip) { try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) { ZipEntry e; while ((e = z.getNextEntry()) != null) if (e.getName().equals("firma")) return true; } catch (IOException e) { } return false; }

    /** Devuelve "" si quedó, o por qué no. */
    static synchronized String pone(Context c, byte[] zip) {
        try {
            TreeMap<String, byte[]> m = new TreeMap<>(); int total = 0;
            try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) { ZipEntry e; byte[] b = new byte[16384]; while ((e = z.getNextEntry()) != null) { ByteArrayOutputStream o = new ByteArrayOutputStream(); int n; while ((n = z.read(b)) > 0) { total += n; if (total > 60000000) return "El archivo es demasiado grande"; o.write(b, 0, n); } if (m.put(e.getName(), o.toByteArray()) != null) return "El archivo está dañado"; } }
            byte[] firma = m.remove("firma"), ver = m.get("version.json"); if (firma == null || ver == null) return "Ese archivo no es una actualización de Campaña";
            StringBuilder s = new StringBuilder(); for (Map.Entry<String, byte[]> e : m.entrySet()) { s.append(e.getKey()).append('\n'); for (byte x : MessageDigest.getInstance("SHA-256").digest(e.getValue())) s.append(String.format("%02x", x)); s.append('\n'); }
            PublicKey k = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(info(c, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners()[0].toByteArray())).getPublicKey();
            Signature f = Signature.getInstance("SHA256withRSA"); f.initVerify(k); f.update(s.toString().getBytes(StandardCharsets.UTF_8)); if (!f.verify(firma)) return "Ese archivo no trae la firma de Campaña. No se instaló";
            JSONObject v = new JSONObject(new String(ver, StandardCharsets.UTF_8)); String n = v.getString("version"); PackageInfo p = info(c, 0);
            if (p.getLongVersionCode() < v.optLong("minApk")) return "Esta versión se instala desde el PC";
            String ya = Datos.pref(c).getString("web", ""); if (compara(n, p.versionName) < 0 || !ya.isEmpty() && compara(n, ya) < 0) return "Ya tienes una versión más nueva";
            for (String x : m.keySet()) if (!x.equals("version.json") && !x.equals("items.json") && !Web.ARCH.contains(x) && !Datos.ARC.matcher(x).matches()) return "El archivo trae algo que no conozco";
            File d = dir(c); d.mkdirs(); Datos.pref(c).edit().remove("web").commit();   // si se corta a la mitad, manda la del APK
            for (Map.Entry<String, byte[]> e : m.entrySet()) { String x = e.getKey(); if (Web.ARCH.contains(x)) Datos.escribir(new File(d, x), e.getValue()); else if (Datos.ARC.matcher(x).matches()) Datos.escribir(Datos.imagen(c, x), e.getValue()); else if (x.equals("items.json")) Datos.unirFichas(c, new JSONObject(new String(e.getValue(), StandardCharsets.UTF_8))); }
            Datos.pref(c).edit().putString("web", n).commit(); return "";
        } catch (Exception e) { return "El archivo está dañado"; }
    }
}
