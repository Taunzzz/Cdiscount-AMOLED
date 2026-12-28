package app.template.patches.example

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly

private val target = Compatibility(
    name = "Cdiscount",
    packageName = "cdiscount.mobile",
    apkFileType = ApkFileType.XAPK,
    targets = listOf(AppTarget(version = "4.40.0-twa", versionCode = 1176, isExperimental = true, minSdk = 32))
)

// Only the visual presentation is changed; no requests, credentials or payment data are intercepted.
private val script = """
(function () {
  'use strict';
  if (location.protocol !== 'https:' || !/(^|\.)cdiscount\.com$/i.test(location.hostname)) return;
  if (window.__nicoAmoledV01) return;
  window.__nicoAmoledV01 = true;
  const style = document.createElement('style');
  style.id = 'nico-amoled-v01';
  style.textContent = `html,body{background-color:#000!important;color:#eee!important;color-scheme:dark!important}
    [data-nico-bg="base"]{background-color:#000!important}
    [data-nico-bg="card"]{background-color:#121212!important}
    [data-nico-fg]{color:#eee!important}
    [data-nico-border]{border-color:#303030!important}`;
  const rgb = s => {
    const m = s.match(/^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)$/i);
    if (!m || (m[4] && Number(m[4]) < .98)) return null;
    return [Number(m[1]), Number(m[2]), Number(m[3])];
  };
  const neutral = c => c && Math.max(...c) - Math.min(...c) <= 24;
  const bright = c => neutral(c) && Math.min(...c) >= 180;
  const dark = c => neutral(c) && Math.max(...c) <= 130;
  let pending = false;
  const skip = /(?:login|signin|sign-in|connexion|auth|checkout|payment|paiement|panier|cart|commande|order|account|compte|captcha)/i;
  function update() {
    pending = false;
    if (!document.documentElement || !document.body) return;
    // Leave login, checkout, account and any page containing a password input untouched.
    if (skip.test(location.hostname + location.pathname) || document.querySelector('input[type="password"]')) {
      style.remove();
      return;
    }
    if (!style.isConnected) document.documentElement.appendChild(style);
    for (const e of document.querySelectorAll('body *')) {
      if (e.closest('img,picture,svg,video,canvas,iframe,object,embed,script,style,input,textarea,select,button,[contenteditable=true]')) continue;
      const s = getComputedStyle(e);
      if (!e.hasAttribute('data-nico-bg') && s.backgroundImage === 'none' && bright(rgb(s.backgroundColor))) {
        e.setAttribute('data-nico-bg', /^(MAIN|HEADER|FOOTER|NAV|SECTION)$/.test(e.tagName) ? 'base' : 'card');
      }
      if (!e.hasAttribute('data-nico-border') && bright(rgb(s.borderTopColor)) && parseFloat(s.borderTopWidth) > 0) e.setAttribute('data-nico-border','');
      if (!e.hasAttribute('data-nico-fg') && dark(rgb(s.color))) e.setAttribute('data-nico-fg','');
    }
  }
  function schedule() { if (!pending) { pending = true; setTimeout(update, 100); } }
  update();
  new MutationObserver(schedule).observe(document.documentElement, {childList:true,subtree:true});
  let path = location.href;
  setInterval(() => { if (location.href !== path) { path = location.href; schedule(); } }, 500);
})();
""".trimIndent()

private fun smaliString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

@Suppress("unused")
val cdiscountAmoledPatch = patch(
    name = "Cdiscount AMOLED (experimental)",
    description = "Use the existing WebView fallback and darken browsing pages. Login and checkout remain unmodified. v0.1.",
    default = false
) {
    compatibleWith(target)
    execute {
        // Verified in the supplied 4.40.0-twa DEX. Keep the official fallback feature gate intact.
        val fallback = mutableClassDefBy("Lcdiscount/mobile/service/BootFallbackService;").methods.single {
            it.name == "isFallbackForced" && it.returnType == "Z" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/content/Context;")
        }
        val pageFinished = mutableClassDefBy("Lcdiscount/mobile/boottracking/BootTrackingWebViewClient;").methods.single {
            it.name == "onPageFinished" && it.returnType == "V" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/webkit/WebView;", "Ljava/lang/String;")
        }
        fallback.returnEarly(true)
        // The app already owns this WebViewClient. Preserve its original callbacks and routing.
        pageFinished.addInstructions(0, """
            if-eqz p1, :done
            const-string t0, ${smaliString(script)}
            const/4 t1, 0x0
            invoke-virtual {p1, t0, t1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
            :done
            nop
        """.trimIndent())
    }
}
