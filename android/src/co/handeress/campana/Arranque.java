package co.handeress.campana;

import android.app.ActivityManager;
import android.app.Application;
import android.app.ApplicationExitInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

/** Que el botón vuelva solo si Xiaomi cierra la app. Con el permiso que da Andrés desde el PC (instalador, opción S) lo prende otra vez; toca solo el renglón de Campaña. */
public final class Arranque extends Application {
    private static final String LISTA = "enabled_accessibility_services";
    @Override public void onCreate() {
        super.onCreate(); Thread.UncaughtExceptionHandler antes = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {   // para saber qué falló: solo el lugar en el código, nunca el contenido
            try { StringBuilder b = new StringBuilder(java.time.LocalDateTime.now().withNano(0) + " "); for (Throwable x = e; x != null && b.length() < 1500; x = x.getCause()) { b.append(x.getClass().getSimpleName()); for (int i = 0; i < x.getStackTrace().length && i < 9; i++) b.append("\n  ").append(x.getStackTrace()[i]); b.append('\n'); } Datos.pref(this).edit().putString("caida", b.toString()).commit(); } catch (Throwable x) { }
            if (antes != null) antes.uncaughtException(t, e); });
    }
    private static ComponentName yo(Context c) { return new ComponentName(c, Servicio.class); }
    private static String sin(Context c) { String s = Settings.Secure.getString(c.getContentResolver(), LISTA); StringBuilder b = new StringBuilder(); if (s != null) for (String x : s.split(":")) if (!x.isEmpty() && !yo(c).equals(ComponentName.unflattenFromString(x))) b.append(b.length() == 0 ? "" : ":").append(x); return b.toString(); }
    /** Activado en los ajustes de Android, funcione o no. */
    static boolean activado(Context c) { String s = Settings.Secure.getString(c.getContentResolver(), LISTA); if (s != null) for (String x : s.split(":")) if (yo(c).equals(ComponentName.unflattenFromString(x))) return true; return false; }
    static boolean puede(Context c) { return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED; }
    private static long ultimo;
    /** Si el botón está caído, lo apaga y lo prende, que es lo que tocaría hacer a mano. */
    static boolean revive(Context x) {
        Context c = x.getApplicationContext(); if (Servicio.vivo != null) return true; if (!puede(c) || !Datos.porque(c).isEmpty()) return false; if (System.currentTimeMillis() - ultimo < 4000) return true; ultimo = System.currentTimeMillis();
        try {
            if (activado(c)) Settings.Secure.putString(c.getContentResolver(), LISTA, sin(c));
            new Handler(Looper.getMainLooper()).postDelayed(() -> { try { String s = sin(c); Settings.Secure.putString(c.getContentResolver(), LISTA, (s.isEmpty() ? "" : s + ":") + yo(c).flattenToString()); Settings.Secure.putInt(c.getContentResolver(), "accessibility_enabled", 1); android.util.Log.i("CAMPANA", "Botón prendido otra vez"); } catch (RuntimeException e) { } }, 500); return true;
        } catch (RuntimeException e) { return false; }
    }
    /** Por qué se cerró la app las últimas veces, según Android. */
    static String cierres(Context c) {
        StringBuilder b = new StringBuilder(); if (Build.VERSION.SDK_INT >= 30) try { for (ApplicationExitInfo i : c.getSystemService(ActivityManager.class).getHistoricalProcessExitReasons(null, 0, 6)) b.append("cierre ").append(new java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.ROOT).format(new java.util.Date(i.getTimestamp()))).append(" razón ").append(i.getReason()).append(' ').append(i.getDescription()).append('\n'); } catch (RuntimeException e) { }
        String k = Datos.pref(c).getString("caida", ""); return b + (k.isEmpty() ? "" : "última falla " + k) + "activado " + activado(c) + ", vivo " + (Servicio.vivo != null) + ", puede revivir " + puede(c) + ", inicio automático " + Xiaomi.inicio(c) + "\n";
    }
}
