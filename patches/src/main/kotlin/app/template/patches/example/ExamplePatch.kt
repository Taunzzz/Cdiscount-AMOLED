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
  if (window.__nicoAmoledV02) return;
  window.__nicoAmoledV02 = true;
  const style = document.createElement('style');
  style.id = 'nico-amoled-v02';
  style.textContent = [
    'html,body{background-color:#000!important;color:#eee!important;color-scheme:dark!important}',
    'html body [data-nico-bg="base"]{background-color:#000!important}',
    'html body [data-nico-bg="card"]{background-color:#121212!important}',
    'html body [data-nico-fg="light"]{color:#f2f2f2!important}',
    'html body [data-nico-border]{border-color:#303030!important}',
    'html body input[data-nico-search]{background:#121212!important;color:#fff!important;caret-color:#fff!important}',
    'html body input[data-nico-search]::placeholder{color:#bdbdbd!important;opacity:1}',
    'html body [data-nico-fg="green"]{color:#69d998!important}',
    'html body [data-nico-fg="red"]{color:#ff7097!important}'
  ].join('\n');

  const skip = /(?:login|signin|sign-in|connexion|auth|checkout|payment|paiement|panier|cart|commande|order|account|compte|captcha)/i;
  const media = 'img,picture,svg,video,canvas,iframe,object,embed,script,style,[contenteditable=true]';
  const rgb = s => {
    const m = s.match(/^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)$/i);
    if (!m || (m[4] && Number(m[4]) < .98)) return null;
    return [Number(m[1]), Number(m[2]), Number(m[3])];
  };
  const neutral = c => c && Math.max(...c) - Math.min(...c) <= 35;
  const luminance = c => c.map(v => { const x=v/255; return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4); }).reduce((s,v,i)=>s+v*[.2126,.7152,.0722][i],0);
  const contrast = (a,b) => {const x=luminance(a), y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);};
  const mediaWrapper = e => e.children.length > 0 && Array.from(e.children).every(x=>x.matches('img,picture,svg,video,canvas'));
  const cleanup = () => {
    style.remove();
    document.querySelectorAll('[data-nico-bg],[data-nico-fg],[data-nico-border],[data-nico-search]').forEach(e=>{
      ['data-nico-bg','data-nico-fg','data-nico-border','data-nico-search'].forEach(k=>e.removeAttribute(k));
    });
  };
  function blocked() {
    return skip.test(location.hostname+location.pathname+location.hash) || document.querySelector('input[type="password"]');
  }
  let pending = false;
  function update() {
    pending = false;
    if (!document.documentElement || !document.body) return;
    if (blocked()) { cleanup(); return; }
    if (!style.isConnected) document.documentElement.appendChild(style);

    const all = Array.from(document.querySelectorAll('body *')).filter(e=>!e.closest(media));
    // Keep saturated colors (brand header, prices, promotional artwork).
    const viewport = window.innerWidth;
    for (const e of all) {
      if (e.matches('input[type="search"],input[type="text"],input:not([type]),input[role="searchbox"]')) {
        if (!e.hasAttribute('data-nico-search')) e.setAttribute('data-nico-search','');
      }
      const s = getComputedStyle(e);
      const bg = rgb(s.backgroundColor);
      if (neutral(bg) && s.backgroundImage==='none' && !mediaWrapper(e) && !e.hasAttribute('data-nico-bg') && !e.matches('input,textarea,select')) {
        const fullWidth = e.clientWidth >= viewport * .88;
        const surface = /^(MAIN|HEADER|FOOTER|NAV|SECTION)$/.test(e.tagName) || fullWidth || Math.max(...bg)<=32;
        e.setAttribute('data-nico-bg',surface?'base':'card');
      }
      const border = rgb(s.borderTopColor);
      if (neutral(border) && Math.min(...border)>100 && parseFloat(s.borderTopWidth)>0 && !e.hasAttribute('data-nico-border')) e.setAttribute('data-nico-border','');
    }
    // Compute the actual background after recoloring, walking through transparent ancestors.
    const backgrounds = new WeakMap();
    function bgOf(e) {
      if (!e) return [0,0,0];
      if (backgrounds.has(e)) return backgrounds.get(e);
      const s=getComputedStyle(e), c=rgb(s.backgroundColor);
      const bg=s.backgroundImage!=='none'?null:(c||bgOf(e.parentElement));
      backgrounds.set(e,bg);
      return bg;
    }
    for (const e of all) {
      if (e.hasAttribute('data-nico-fg') || e.matches('input,textarea,select')) continue;
      const s=getComputedStyle(e), fg=rgb(s.color), bg=bgOf(e);
      if (!fg || !bg || !neutral(bg) || luminance(bg)>.16 || contrast(fg,bg)>=4.5) continue;
      let kind='light';
      if (!neutral(fg) && fg[1]>fg[0]*1.18 && fg[1]>fg[2]*1.10) kind='green';
      else if (!neutral(fg) && fg[0]>fg[1]*1.18 && fg[0]>fg[2]*.94) kind='red';
      e.setAttribute('data-nico-fg',kind);
    }
  }
  function schedule() { if (!pending) { pending=true; setTimeout(update,180); } }
  update();
  new MutationObserver(records=>{
    for (const r of records) if (r.type==='attributes' && r.target instanceof Element) {
      ['data-nico-bg','data-nico-fg','data-nico-border'].forEach(k=>r.target.removeAttribute(k));
    }
    schedule();
  }).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','style']});
  let path=location.href;
  setInterval(()=>{if(location.href!==path){path=location.href;cleanup();schedule();}},500);
})();
""".trimIndent()

private fun smaliString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

@Suppress("unused")
val cdiscountAmoledPatch = patch(
    name = "Cdiscount AMOLED (experimental)",
    description = "Use the existing WebView fallback and darken browsing pages. Improved black backgrounds, readable labels and dark search; preserves brand colors. v0.2.",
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
