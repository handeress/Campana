package co.handeress.campana;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/** Aviso fijo y sin sonido: dentro del chat, bajar la barra y tocarlo abre el panel encima. */
final class Aviso {
    static void quitar(Context c) { c.getSystemService(NotificationManager.class).cancel(1); }
    /** Con el botón prendido no hace falta. */
    static void poner(Context c) {
        if (Servicio.vivo != null || Datos.apagado(c)) { quitar(c); return; }
        try {
            NotificationManager m = c.getSystemService(NotificationManager.class); NotificationChannel k = new NotificationChannel("enviar", "Enviar ficha", NotificationManager.IMPORTANCE_LOW); k.setShowBadge(false); m.createNotificationChannel(k);
            PendingIntent p = PendingIntent.getActivity(c, 1, new Intent(c, PanelActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            m.notify(1, new Notification.Builder(c, "enviar").setSmallIcon(R.drawable.boton).setColor(0xffc2410c).setContentTitle("Enviar ficha").setContentText("Toca para escoger qué mandar").setContentIntent(p).setOngoing(true).setShowWhen(false).build());
        } catch (RuntimeException e) { /* sin permiso de avisos, la app sigue sirviendo desde su ícono */ }
    }
}
