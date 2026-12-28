package nico.amoled;

import android.graphics.Color;
import android.app.Activity;
import android.os.Build;
import android.window.OnBackInvokedDispatcher;
import android.webkit.WebView;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.util.Arrays;
import java.util.HashSet;

/** Registers only a local, visual script. No JavaScript bridge or network interception. */
public final class DocumentStart {
    private DocumentStart() {}

    /** Handle gesture and button Back on API 33+, where legacy key events
     * are no longer sufficient. The Activity owns the callback's lifetime. */
    public static void installBackNavigation(Activity activity, WebView view) {
        if (activity == null || view == null || Build.VERSION.SDK_INT < 33) return;
        Api33.install(activity, view);
    }

    @android.annotation.TargetApi(33)
    private static final class Api33 {
        static void install(Activity activity, WebView view) {
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (view.canGoBack()) {
                        view.goBack();
                    } else {
                        activity.finishAfterTransition();
                    }
                });
        }
    }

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
