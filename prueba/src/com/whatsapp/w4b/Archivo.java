package com.whatsapp.w4b;
import android.content.*; import android.database.*; import android.net.Uri; import android.os.ParcelFileDescriptor; import android.provider.OpenableColumns; import java.io.*;
public class Archivo extends ContentProvider {
    File f(Uri u) { return new File(getContext().getCacheDir(), u.getLastPathSegment()); }
    public boolean onCreate() { return true; } public String getType(Uri u) { return "text/plain"; }
    public ParcelFileDescriptor openFile(Uri u, String m) throws FileNotFoundException { return ParcelFileDescriptor.open(f(u), ParcelFileDescriptor.MODE_READ_ONLY); }
    public Cursor query(Uri u, String[] p, String s, String[] a, String o) { MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME}); c.addRow(new Object[]{f(u).getName()}); return c; }
    public Uri insert(Uri u, ContentValues v) { return null; } public int update(Uri u, ContentValues v, String s, String[] a) { return 0; } public int delete(Uri u, String s, String[] a) { return 0; }
}
