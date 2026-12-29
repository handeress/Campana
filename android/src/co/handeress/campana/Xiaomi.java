package co.handeress.campana;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Process;
import android.provider.Settings;

/** Xiaomi trae apagado un permiso propio: abrir ventanas estando en segundo plano. Sin él, el botón no puede abrir las imágenes en WhatsApp. */
final class Xiaomi {
    private Xiaomi() { }
    /** 1 permitido, 0 falta, -1 no es Xiaomi o no se puede saber. */
    static int ventanas(Context c) { return op(c, 10021); }
    /** Inicio automático: sin él, Xiaomi no deja que el botón vuelva cuando cierra la app. */
    static int inicio(Context c) { return op(c, 10008); }
    private static int op(Context c, int cual) {
        if (!android.os.Build.MANUFACTURER.equalsIgnoreCase("xiaomi")) return -1;
        try { Object r = AppOpsManager.class.getMethod("checkOpNoThrow", int.class, int.class, String.class).invoke(c.getSystemService(Context.APP_OPS_SERVICE), cual, Process.myUid(), c.getPackageName()); return ((Integer) r) == AppOpsManager.MODE_ALLOWED ? 1 : 0; } catch (Exception e) { return -1; }
    }
    static void abreInicio(Context c) {
        try { c.startActivity(new Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")); }
        catch (RuntimeException e) { c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.getPackageName()))); }
    }
    static void abre(Context c) {
        try { c.startActivity(new Intent("miui.intent.action.APP_PERM_EDITOR").setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity").putExtra("extra_pkgname", c.getPackageName())); }
        catch (RuntimeException e) { c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.getPackageName()))); }
    }
}
