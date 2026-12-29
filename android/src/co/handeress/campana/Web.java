package co.handeress.campana;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.util.Arrays;
import java.util.HashSet;

/** Página propia dentro del APK. Lo único que sale a internet es api.github.com. */
final class Web {
    static final String HOST = "appassets.androidplatform.net";
    private static final HashSet<String> ARCH = new HashSet<>(Arrays.asList("index.html", "panel.html", "logica.js", "uso.js", "solicitudes.js"));
    @SuppressLint("SetJavaScriptEnabled")
    static WebView crear(Context c, Runnable alMorir) {
        WebView w = new WebView(c);
        w.getSettings().setJavaScriptEnabled(true); w.getSettings().setAllowFileAccess(false); w.getSettings().setAllowContentAccess(true); w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setTextZoom(100);
        w.setWebViewClient(new WebViewClient() {
            /** Con poca memoria Android cierra la página: se vuelve a abrir, sin tumbar la app ni el botón. */
            @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) { alMorir.run(); return true; }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl(); String s = u.getScheme(), p = u.getPath();
                if ("https".equals(s) && "api.github.com".equals(u.getHost()) || "blob".equals(s) || "content".equals(s) || "data".equals(s)) return null;
                try { if ("https".equals(s) && HOST.equals(u.getHost()) && p != null) {
                    String n = p.substring(1);
                    if (ARCH.contains(n)) return new WebResourceResponse(n.endsWith(".js") ? "application/javascript" : "text/html", "UTF-8", c.getAssets().open(n));
                    if (n.startsWith("img/") && Datos.IMG.matcher(n.substring(4)).matches()) return new WebResourceResponse("image/jpeg", null, new FileInputStream(Datos.imagen(c, n.substring(4))));
                } } catch (Exception e) { /* 404 */ }
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0]));
            }
        });
        return w;
    }
}
