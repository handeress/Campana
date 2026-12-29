package co.handeress.campana;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Le presta a WhatsApp, solo para leer, las imágenes y los PDF de la ficha que se está enviando. */
public final class Imagenes extends ContentProvider {
    static final String AUT = "co.handeress.campana.imagenes";
    static Uri uri(String nombre) { return Uri.parse("content://" + AUT + "/" + nombre); }
    /** El PDF le llega al cliente con su nombre, no con el interno. */
    static Uri uri(String n, String nombre) { return new Uri.Builder().scheme("content").authority(AUT).appendPath(n).appendPath(nombre.replaceAll("[\\\\/:*?\"<>|]", " ").trim()).build(); }
    @Override public boolean onCreate() { return true; }
    private File archivo(Uri u) {
        java.util.List<String> l = u.getPathSegments(); String n = l.isEmpty() ? null : l.get(0);
        if (n == null || l.size() > 2 || !Datos.ARC.matcher(n).matches()) throw new IllegalArgumentException("Imagen desconocida");
        return Datos.imagen(getContext(), n);
    }
    @Override public String getType(Uri u) { return archivo(u).getName().endsWith(".pdf") ? "application/pdf" : "image/jpeg"; }
    @Override public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
        if (!"r".equals(modo)) throw new FileNotFoundException("Solo lectura");
        return ParcelFileDescriptor.open(archivo(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        File f = archivo(u); String[] c = p == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : p;
        MatrixCursor m = new MatrixCursor(c); Object[] v = new Object[c.length];
        for (int i = 0; i < c.length; i++) { if (OpenableColumns.DISPLAY_NAME.equals(c[i])) v[i] = u.getPathSegments().size() == 2 ? u.getLastPathSegment() : f.getName(); if (OpenableColumns.SIZE.equals(c[i])) v[i] = f.length(); }
        m.addRow(v); return m;
    }
    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
}
