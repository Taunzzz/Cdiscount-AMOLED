package nico.amoled;

import android.graphics.Color;
import android.webkit.WebView;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.util.Arrays;
import java.util.HashSet;

/** Registers only a local, visual script. No JavaScript bridge or network interception. */
public final class DocumentStart {
    private DocumentStart() {}

    public static void install(WebView view, String script) {
        if (view == null) return;
        view.setBackgroundColor(Color.BLACK);
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(view, script,
                    new HashSet<>(Arrays.asList("https://cdiscount.com", "https://*.cdiscount.com")));
            }
        } catch (RuntimeException | LinkageError unavailable) {
            // The original page-finished callback remains as a fallback.
            android.util.Log.w("NicoAMOLED", "Document-start script unavailable", unavailable);
        }
    }
}
