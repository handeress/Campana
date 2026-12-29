package co.handeress.campana;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Iterator;
import org.json.JSONObject;

/** Un solo aviso al día, a las 8:30 a. m., y solo si hay clientes por seguir. No nombra a nadie en la pantalla bloqueada. */
public final class Recordatorio extends BroadcastReceiver {
    static void programa(Context c) {
        LocalDateTime a = LocalDateTime.now().withHour(8).withMinute(30).withSecond(0); if (!a.isAfter(LocalDateTime.now())) a = a.plusDays(1);
        try { c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.RTC_WAKEUP, a.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), AlarmManager.INTERVAL_DAY, PendingIntent.getBroadcast(c, 3, new Intent(c, Recordatorio.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)); } catch (RuntimeException e) { }
    }
    /** Cada media hora mira si el botón sigue vivo; solo si Andrés dio el permiso de prenderlo. */
    static void vigila(Context c) { if (Arranque.puede(c)) try { c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.ELAPSED_REALTIME, android.os.SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_HALF_HOUR, AlarmManager.INTERVAL_HALF_HOUR, PendingIntent.getBroadcast(c, 5, new Intent(c, Recordatorio.class).setAction("vigia"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)); } catch (RuntimeException e) { } }
    static int cuantos(Context c) {
        String hoy = LocalDate.now().toString(); int n = 0; JSONObject x = Datos.contactos(c);
        for (Iterator<String> k = x.keys(); k.hasNext(); ) { JSONObject r = x.optJSONObject(k.next()); if (r == null || r.optBoolean("del")) continue; String s = r.optString("seguir"), e = r.optString("estado"); if (!s.isEmpty() && s.compareTo(hoy) <= 0 && !e.equals("vendido") && !e.equals("no interesado")) n++; }
        return n;
    }
    @Override public void onReceive(Context c, Intent i) {
        Arranque.revive(c); if ("vigia".equals(i.getAction())) return; if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) { programa(c); vigila(c); return; }
        int n = cuantos(c); NotificationManager m = c.getSystemService(NotificationManager.class); if (n == 0) { m.cancel(2); return; }
        m.createNotificationChannel(new NotificationChannel("seguir", "Clientes por seguir", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent p = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class).putExtra("ver", "seguir").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        try { m.notify(2, new Notification.Builder(c, "seguir").setSmallIcon(R.drawable.boton).setColor(0xffc2410c).setContentTitle(n == 1 ? "1 cliente por seguir" : n + " clientes por seguir").setContentText("Toca para ver quiénes son").setContentIntent(p).setAutoCancel(true).build()); } catch (RuntimeException e) { }
    }
}
