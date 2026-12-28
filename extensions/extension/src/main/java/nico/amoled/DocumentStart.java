package nico.amoled;

import android.graphics.Color;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.webkit.WebBackForwardList;
import android.webkit.WebHistoryItem;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.WebResourceResponse;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.WeakHashMap;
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
        trace(view).activity = new WeakReference<>(activity);
        Api33.install(activity, view);
    }

    @android.annotation.TargetApi(33)
    private static final class Api33 {
        static void install(Activity activity, WebView view) {
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (view.canGoBack()) {
                        traceBack(view);
                        view.goBack();
                        view.postDelayed(() -> traceBackSettled(view), 900);
                        view.postDelayed(() -> traceBackSettled(view), 2200);
                    } else {
                        activity.finishAfterTransition();
                    }
                });
        }
    }

    // Debug only: volatile, bounded, coarse navigation metadata. No URLs,
    // paths, query strings, titles, page text or form data are retained.
    private static final WeakHashMap<WebView, NavTrace> traces = new WeakHashMap<>();

    private static final class NavTrace {
        final long epoch = SystemClock.elapsedRealtime();
        final ArrayDeque<String> events = new ArrayDeque<>();
        WeakReference<Activity> activity = new WeakReference<>(null);
        WeakReference<TextView> button = new WeakReference<>(null);
        boolean enabled;
        boolean sensitive;
        BackAttempt back;
        void add(String event) {
            if (events.size() == 32) events.removeFirst();
            events.addLast((SystemClock.elapsedRealtime() - epoch) + "ms " + event);
        }
    }

    // A one-shot recovery is armed only by an explicit Android Back.
    // Keep indexes and timing, not URLs or page contents.
    private static final class BackAttempt {
        final int origin, size;
        final long began = SystemClock.elapsedRealtime();
        boolean started, failed, finished;
        BackAttempt(int origin, int size) { this.origin = origin; this.size = size; }
    }

    private static String itemUrl(WebBackForwardList list, int index) {
        if (index < 0 || index >= list.getSize()) return null;
        WebHistoryItem item = list.getItemAtIndex(index);
        return item == null ? null : item.getUrl();
    }

    private static boolean safeHistoryDestination(String address) {
        if (address == null || sensitive(address)) return false;
        Uri uri = Uri.parse(address);
        if (!"https".equalsIgnoreCase(uri.getScheme())) return false;
        String kind = category(address);
        return "CD-web".equals(kind) || "CD-compte".equals(kind) ||
            "CD-commande".equals(kind);
    }

    private static void armBack(WebView view, NavTrace t) {
        t.back = null;
        WebBackForwardList list = view.copyBackForwardList();
        int index = list.getCurrentIndex();
        String source = category(view.getUrl());
        if (index < 2 || !("CD-web".equals(source) || "CD-compte".equals(source)) ||
            !safeHistoryDestination(view.getUrl()) ||
            !"CD-commande".equals(category(itemUrl(list, index - 1)))) return;
        if (!safeHistoryDestination(itemUrl(list, index - 2))) {
            t.add("Recuperation non armee: page precedente non reconnue");
            return;
        }
        t.back = new BackAttempt(index, list.getSize());
    }

    private static void recoverBack(WebView view, NavTrace t, BackAttempt a) {
        try {
            if (t.back != a) return;
            Activity activity = t.activity.get();
            if (activity == null || activity.isFinishing() || activity.isDestroyed() ||
                !view.isAttachedToWindow() || !activity.hasWindowFocus() || SystemClock.elapsedRealtime() - a.began > 3000) {
                t.back = null; return;
            }
            WebBackForwardList list = view.copyBackForwardList();
            int index = list.getCurrentIndex();
            if (list.getSize() != a.size || (index != a.origin && index != a.origin - 1)) {
                t.back = null; return;
            }
            if (!a.finished || index != a.origin - 1) {
                view.postDelayed(() -> recoverBack(view, t, a), 120);
                return;
            }
            // Only step past the confirmed failed history entry. Do not retry
            // it, reload it, submit a form, or bypass security/HTTP errors.
            String current = view.getUrl();
            String failedEntry = itemUrl(list, index);
            if (!a.failed || !"CD-commande".equals(category(failedEntry)) ||
                !(failedEntry.equals(current) || "erreur-WebView".equals(category(current))) ||
                !safeHistoryDestination(itemUrl(list, index - 1)) || !view.canGoBack()) {
                t.back = null; return;
            }
            t.back = null;
            t.add("Saut unique entree commande en erreur -1 | " + history(view));
            view.goBack();
            view.postDelayed(() -> traceBackSettled(view), 900);
        } catch (RuntimeException ignored) { t.back = null; }
    }

    private static NavTrace trace(WebView view) {
        NavTrace result = traces.get(view);
        if (result == null) { result = new NavTrace(); traces.put(view, result); }
        return result;
    }

    private static String category(String address) {
        if (address == null || address.isEmpty()) return "vide";
        try {
            Uri uri = Uri.parse(address);
            String scheme = uri.getScheme();
            if (scheme == null) return "sans-schema";
            scheme = scheme.toLowerCase(Locale.ROOT);
            if ("http".equals(scheme) || "https".equals(scheme)) {
                String host = uri.getHost();
                if (host == null) return "web-inconnu";
                host = host.toLowerCase(Locale.ROOT);
                if ("clients.cdiscount.com".equals(host)) return "CD-compte";
                if ("order.cdiscount.com".equals(host)) return "CD-commande";
                if ("www.cdiscount.com".equals(host) || "cdiscount.com".equals(host)) return "CD-web";
                if (host.endsWith(".cdiscount.com")) return "CD-autre";
                return "web-externe";
            }
            if ("chrome-error".equals(scheme)) return "erreur-WebView";
            if ("about".equals(scheme)) return "about";
            if ("data".equals(scheme)) return "data";
            if ("file".equals(scheme) || "content".equals(scheme)) return "local";
            return "schema-autre";
        } catch (RuntimeException ignored) { return "inconnu"; }
    }

    // Conservative classification for diagnostics and safe recovery destinations.
    private static boolean sensitive(String address) {
        if (address == null) return false;
        try {
            Uri uri = Uri.parse(address);
            String host = uri.getHost();
            if (host == null) return false;
            host = host.toLowerCase(Locale.ROOT);
            if (!host.equals("cdiscount.com") && !host.endsWith(".cdiscount.com")) {
                // A third-party web page might host a payment or login.
                String scheme = uri.getScheme();
                return "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
            }
            String path = uri.getPath();
            String route = ((path == null ? "" : path) + "#" +
                (uri.getFragment() == null ? "" : uri.getFragment())).toLowerCase(Locale.ROOT);
            if (host.matches(".*(?:^|\\.)(auth|authentication|login|secure|checkout|payment|paiement)(?:\\.|$).*")) return true;
            if (route.matches(".*(login|connexion|auth|oauth|password|checkout|payment|paiement|card|carte-bancaire|3ds|3d-secure|billing|register|inscription).*")) return true;
            if ("order.cdiscount.com".equals(host) && !route.matches("^/(account|customer|basket|cart|panier)(/|\\.|#|$).*")) return true;
            for (String key : new String[]{"tab","step","stage","page","view","action"}) {
                String value = uri.getQueryParameter(key);
                if (value != null && value.toLowerCase(Locale.ROOT).matches("cards?|payment.*|paiement|checkout|billing|login|connexion|password|auth|3ds")) return true;
            }
            return false;
        } catch (RuntimeException ignored) { return true; }
    }

    private static String history(WebView view) {
        WebBackForwardList list = view.copyBackForwardList();
        int index = list.getCurrentIndex();
        StringBuilder out = new StringBuilder("hist ").append(index + 1).append('/').append(list.getSize());
        for (int i = Math.max(0, index - 2); i < Math.min(list.getSize(), index + 2); i++) {
            WebHistoryItem item = list.getItemAtIndex(i);
            out.append(i == index ? " [* " : " [").append(i + 1).append(':')
                .append(category(item == null ? null : item.getUrl())).append(']');
        }
        return out.toString();
    }

    private static void traceBack(WebView view) {
        try {
            NavTrace t = trace(view);
            t.enabled = true;
            t.sensitive = sensitive(view.getUrl());
            t.add("Retour " + category(view.getUrl()) + " | " + history(view));
            armBack(view, t);
            showNav(view, t);
        } catch (RuntimeException ignored) { /* diagnostics never block Back */ }
    }

    private static void traceBackSettled(WebView view) {
        try {
            if (!view.isAttachedToWindow()) return;
            NavTrace t = trace(view);
            t.sensitive = sensitive(view.getUrl());
            t.add("Apres retour " + category(view.getUrl()) + " | " + history(view));
            showNav(view, t);
        } catch (RuntimeException ignored) {}
    }

    public static void tracePage(WebView view, String address, boolean finished) {
        if (view == null) return;
        try {
            NavTrace t = trace(view);
            t.sensitive = sensitive(address);
            t.add((finished ? "Fin " : "Debut ") + category(address) + " | " + history(view));
            BackAttempt a = t.back;
            if (a != null) {
                if (SystemClock.elapsedRealtime() - a.began > 3000) t.back = null;
                else if (!finished) {
                    if (a.started || !"CD-commande".equals(category(address))) t.back = null;
                    else a.started = true;
                } else if (a.started) {
                    if (a.failed && "CD-commande".equals(category(address))) a.finished = true;
                    // A normal successful navigation is never skipped.
                    else t.back = null;
                }
            }
            showNav(view, t);
        } catch (RuntimeException ignored) {}
    }

    public static void traceError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (view == null || request == null || error == null || !request.isForMainFrame()) return;
        try {
            NavTrace t = trace(view);
            t.add("Erreur principale code " + error.getErrorCode() + " | " + history(view));
            BackAttempt a = t.back;
            if (a != null) {
                WebBackForwardList list = view.copyBackForwardList();
                String target = itemUrl(list, a.origin - 1);
                String failed = request.getUrl().toString();
                if (a.started && !a.failed && error.getErrorCode() == -1 &&
                    SystemClock.elapsedRealtime() - a.began <= 3000 &&
                    list.getSize() == a.size && target != null && target.equals(failed) &&
                    "CD-commande".equals(category(failed))) {
                    a.failed = true;
                    view.postDelayed(() -> recoverBack(view, t, a), 120);
                } else {
                    t.back = null;
                    t.add("Recuperation annulee: erreur non associee au retour");
                }
            }
            showNav(view, t);
        } catch (RuntimeException ignored) {}
    }

    public static void traceHttpError(WebView view, WebResourceRequest request, WebResourceResponse error) {
        if (view == null || request == null || error == null || !request.isForMainFrame()) return;
        try {
            NavTrace t = trace(view);
            t.back = null;
            t.add("HTTP principal " + error.getStatusCode() + " | " + history(view));
            showNav(view, t);
        } catch (RuntimeException ignored) {}
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static void showNav(WebView view, NavTrace t) {
        TextView existing = t.button.get();
        if (!t.enabled || t.sensitive) {
            if (existing != null) existing.setVisibility(View.GONE);
            return;
        }
        Activity activity = t.activity.get();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (existing != null && existing.getParent() != null) {
            existing.setVisibility(View.VISIBLE);
            return;
        }
        TextView button = new TextView(activity);
        button.setText("NAV");
        button.setTextColor(Color.WHITE);
        button.setTextSize(12);
        button.setContentDescription("Diagnostic navigation");
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(activity, 12), dp(activity, 9), dp(activity, 12), dp(activity, 9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff242424);
        bg.setStroke(dp(activity, 1), 0xff888888);
        bg.setCornerRadius(dp(activity, 9));
        button.setBackground(bg);
        button.setElevation(dp(activity, 8));
        button.setOnClickListener(v -> {
            try {
                String report = "V0.20 NAV (local)\n" + history(view) + "\n" +
                    String.join("\n", t.events);
                new AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("Diagnostic navigation")
                    .setMessage(report)
                    .setNegativeButton("Fermer", null)
                    .setNeutralButton("Masquer", (dialog, which) -> {
                        t.enabled = false; button.setVisibility(View.GONE);
                    })
                    .setPositiveButton("Copier", (dialog, which) -> {
                        try {
                            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("AMOLED NAV", report));
                        } catch (RuntimeException ignored) {}
                    }).show();
            } catch (RuntimeException ignored) {}
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM | Gravity.START);
        lp.setMargins(dp(activity, 12), 0, dp(activity, 12), dp(activity, 112));
        activity.addContentView(button, lp);
        t.button = new WeakReference<>(button);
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
