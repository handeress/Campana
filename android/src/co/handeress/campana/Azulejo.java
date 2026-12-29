package co.handeress.campana;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Prender y apagar el botón desde los accesos rápidos, sin abrir la app. */
public final class Azulejo extends TileService {
    @Override public void onStartListening() { pinta(); }
    private void pinta() { Tile t = getQsTile(); if (t == null) return; boolean si = Datos.porque(this).isEmpty(), cae = si && Servicio.vivo == null && !Arranque.puede(this); t.setState(si && !cae ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE); t.setLabel("Campaña"); t.setSubtitle(cae ? "Toca para activar" : si ? "Prendido" : "Apagado"); t.updateTile(); }
    @SuppressLint("StartActivityAndCollapseDeprecated") @Override public void onClick() {
        boolean si = Datos.porque(this).isEmpty();
        if (si && Servicio.vivo == null) { if (!Arranque.revive(this)) { Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 4, i, PendingIntent.FLAG_IMMUTABLE)); else startActivityAndCollapse(i); } }
        else { Datos.apaga(this, si); if (!si) Arranque.revive(this); }
        pinta();
    }
}
