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
  if (window.__nicoAmoledV03) return;
  window.__nicoAmoledV03 = true;
  const style = document.createElement('style');
  style.id = 'nico-amoled-v03';
  style.textContent = [
    'html,body{background-color:#000!important;color:#eee!important;color-scheme:dark!important}',
    'html body [data-nico-bg="base"]{background-color:#000!important}',
    'html body [data-nico-bg="card"]{background-color:#121212!important}',
    'html body [data-nico-fg="light"]{color:#f2f2f2!important}',
    'html body [data-nico-border]{border-color:#303030!important}',
    'html body input[data-nico-search]{background:#121212!important;color:#fff!important;caret-color:#fff!important}',
    'html body input[data-nico-search]::placeholder{color:#bdbdbd!important;opacity:1}',
    'html body [data-nico-fg="green"]{color:#69d998!important}',
    'html body [data-nico-fg="red"]{color:#ff7097!important}',
    'html body [data-nico-fg="blue"]{color:#9797ff!important}'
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
  let themed = false;
  const control = 'button,[role="button"],[role="tab"],[role="option"],[role="radio"]';
  function update(elements) {
    if (!document.documentElement || !document.body) return;
    if (blocked()) {
      if (themed) { cleanup(); themed=false; }
      return;
    }
    const first = !themed;
    if (!style.isConnected) document.documentElement.appendChild(style);
    themed = true;
    const all = (first || !elements ? Array.from(document.querySelectorAll('body *')) : Array.from(elements))
      .filter(e=>e.isConnected && !e.closest(media) && e!==document.body && e!==document.documentElement);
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
      const bg=c || (s.backgroundImage==='none' || e.closest(control) ? bgOf(e.parentElement) : null);
      backgrounds.set(e,bg);
      return bg;
    }
    for (const e of all) {
      if (e.hasAttribute('data-nico-fg') || e.matches('input,textarea,select')) continue;
      if (e.closest('[disabled],[aria-disabled="true"]')) continue;
      const s=getComputedStyle(e), bg=bgOf(e);
      const alphaMatch=s.color.match(/^rgba\([^)]*,\s*([\d.]+)\)$/i);
      const fg=rgb(alphaMatch?s.color.replace(/,\s*[\d.]+\)$/,', 1)'):s.color);
      if (!fg || !bg || !neutral(bg) || luminance(bg)>.16) continue;
      const alpha=alphaMatch?Number(alphaMatch[1]):1;
      const visible=fg.map((v,i)=>Math.round(v*alpha+bg[i]*(1-alpha)));
      if (contrast(visible,bg)>=4.5) continue;
      let kind='light';
      if (!neutral(fg) && fg[1]>fg[0]*1.18 && fg[1]>fg[2]*1.10) kind='green';
      else if (!neutral(fg) && fg[0]>fg[1]*1.18 && fg[0]>fg[2]*.94) kind='red';
      else if (!neutral(fg) && fg[2]>fg[1]*1.15 && fg[2]>fg[0]*1.15) kind='blue';
      e.setAttribute('data-nico-fg',kind);
    }
  }
  update();
  new MutationObserver(records=>{
    const changed=new Set();
    for (const r of records) {
      if (r.type==='attributes' && r.target instanceof Element) {
        changed.add(r.target);
      } else {
        for (const node of r.addedNodes) {
          if (!(node instanceof Element) || node===style) continue;
          changed.add(node);
          node.querySelectorAll('*').forEach(e=>changed.add(e));
        }
      }
    }
    // Never strip dark attributes on scroll/class changes. Apply new tiles
    // in the same mutation callback, before the next browser paint.
    if (changed.size || blocked() || !themed) update(changed);
  }).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','style','type']});
  let path=location.href;
  setInterval(()=>{if(location.href!==path){path=location.href;update();}},250);
})();
""".trimIndent()

private fun smaliString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

@Suppress("unused")
val cdiscountAmoledPatch = patch(
    name = "Cdiscount AMOLED (experimental)",
    description = "Use the existing WebView fallback and darken browsing pages. Stable theme on scrolling, black WebView backing and generic low-contrast controls; preserves brand colors. v0.3.",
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
            const t0, -0x1000000
            invoke-virtual {p1, t0}, Landroid/webkit/WebView;->setBackgroundColor(I)V
            const-string t0, ${smaliString(script)}
            const/4 t1, 0x0
            invoke-virtual {p1, t0, t1}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V
            :done
            nop
        """.trimIndent())
    }
}
