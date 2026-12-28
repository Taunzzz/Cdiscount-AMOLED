package app.template.patches.example

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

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
  if (window.top !== window) return;
  if (location.protocol !== 'https:' || !/(^|\.)cdiscount\.com$/i.test(location.hostname)) return;
  if (window.__nicoAmoledV05) return;
  window.__nicoAmoledV05 = true;
  const startedAt = Math.round(performance.now());
  const style = document.createElement('style');
  style.id = 'nico-amoled-v05';
  style.textContent = [
    'html,body{background-color:#000!important;color:#eee!important;color-scheme:dark!important}',
    'html body [data-nico-bg="base"]{background-color:#000!important;transition:none!important}',
    'html body [data-nico-bg="card"]{background-color:#121212!important;transition:none!important}',
    'html body [data-nico-flat]{background-image:none!important}',
    'html body [data-nico-fg]{-webkit-text-fill-color:currentColor!important;transition:none!important}',
    'html body [data-nico-opacity]{opacity:1!important}',
    'html body [data-nico-fg="light"]{color:#f2f2f2!important}',
    'html body [data-nico-border]{border-color:#303030!important}',
    'html body input[data-nico-search]{background:#121212!important;color:#fff!important;caret-color:#fff!important}',
    'html body input[data-nico-search]::placeholder{color:#bdbdbd!important;opacity:1}',
    'html body [data-nico-fg="green"]{color:#69d998!important}',
    'html body [data-nico-fg="red"]{color:#ff7097!important}',
    'html body [data-nico-fg="blue"]{color:#b0b0ff!important}'
  ].join('\n');

  const skip = /(?:login|signin|sign-in|connexion|auth|checkout|payment|paiement|panier|cart|commande|order|account|compte|captcha)/i;
  const media = '[data-nico-inspector],img,picture,svg,video,canvas,iframe,object,embed,script,style,[contenteditable=true]';
  const rgba = s => {
    const m = (s || '').match(/^rgba?\(\s*([\d.]+)[,\s]+([\d.]+)[,\s]+([\d.]+)(?:\s*[,/]\s*([\d.]+)(%)?)?\s*\)$/i);
    if (!m) return null;
    return [Number(m[1]), Number(m[2]), Number(m[3]),m[4]===undefined?1:Number(m[4])/(m[5]?100:1)];
  };
  const rgb = s => { const c=rgba(s);return c&&c[3]>=.98?c.slice(0,3):null; };
  const composite = (c,b) => c.slice(0,3).map((v,i)=>Math.round(v*c[3]+b[i]*(1-c[3])));
  const neutralGradient = s => {
    if (!/^(?:repeating-)?(?:linear|radial)-gradient\(/.test(s)) return false;
    const stops=s.match(/rgba?\([^)]*\)/g);
    return !!stops && stops.length>=2 && stops.every(x=>{
      const c=rgba(x); return c && c[3]>.95 && neutral(c.slice(0,3));
    });
  };
  const neutral = c => c && Math.max(...c) - Math.min(...c) <= 35;
  const luminance = c => c.map(v => { const x=v/255; return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4); }).reduce((s,v,i)=>s+v*[.2126,.7152,.0722][i],0);
  const contrast = (a,b) => {const x=luminance(a), y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);};
  const mediaWrapper = e => e.children.length > 0 && Array.from(e.children).every(x=>x.matches('img,picture,svg,video,canvas'));
  const cleanup = () => {
    style.remove();
    document.querySelector('[data-nico-inspector]')?.remove();
    document.querySelectorAll('[data-nico-bg],[data-nico-fg],[data-nico-border],[data-nico-search],[data-nico-flat],[data-nico-opacity]').forEach(e=>{
      ['data-nico-bg','data-nico-fg','data-nico-border','data-nico-search','data-nico-flat','data-nico-opacity'].forEach(k=>e.removeAttribute(k));
    });
  };
  function blocked() {
    return skip.test(location.hostname+location.pathname+location.hash) || document.querySelector('input[type="password"]');
  }
  let themed = false;
  const control = 'button,[role="button"],[role="tab"],[role="option"],[role="radio"]';
  function update(elements) {
    if (!document.documentElement) return;
    if (blocked()) {
      if (themed || style.isConnected) { cleanup(); themed=false; }
      return;
    }
    if (!style.isConnected) document.documentElement.appendChild(style);
    if (!document.body) return;
    const first = !themed;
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
      const flat = neutralGradient(s.backgroundImage);
      if ((neutral(bg) && s.backgroundImage==='none' || flat) && !mediaWrapper(e) && !e.hasAttribute('data-nico-bg') && !e.matches('input,textarea,select')) {
        const fullWidth = e.clientWidth >= viewport * .88;
        const surface = /^(MAIN|HEADER|FOOTER|NAV|SECTION)$/.test(e.tagName) || fullWidth || (bg && Math.max(...bg)<=32);
        e.setAttribute('data-nico-bg',surface?'base':'card');
        if (flat) e.setAttribute('data-nico-flat','');
      }
      const border = rgb(s.borderTopColor);
      if (neutral(border) && Math.min(...border)>100 && parseFloat(s.borderTopWidth)>0 && !e.hasAttribute('data-nico-border')) e.setAttribute('data-nico-border','');
    }
    // Measure contrast including translucent backgrounds and opacity on
    // controls/labels, and preserve saturated promotional surfaces.
    const backgrounds = new WeakMap();
    function bgOf(e) {
      if (!e) return [0,0,0];
      if (backgrounds.has(e)) return backgrounds.get(e);
      const s=getComputedStyle(e), c=rgba(s.backgroundColor);
      let bg=null;
      if (s.backgroundImage==='none') {
        if (c && c[3]>=.98) bg=c.slice(0,3);
        else { const parent=bgOf(e.parentElement); if (parent) bg=c?composite(c,parent):parent; }
      } else if (e.closest(control)) {
        const parent=bgOf(e.parentElement);
        if (parent) bg=c?composite(c,parent):parent;
      }
      backgrounds.set(e,bg);
      return bg;
    }
    const labelControl = control+',a,label,[role="link"],[role="menuitem"],[role="checkbox"]';
    for (const e of all) {
      if (e.matches('input,textarea,select') || e.closest('[disabled],[aria-disabled="true"]')) continue;
      const leaf=Array.from(e.childNodes).some(n=>n.nodeType===3 && n.textContent.trim());
      if (!leaf) continue;
      const s=getComputedStyle(e), bg=bgOf(e);
      const fg=rgba(s.webkitTextFillColor)||rgba(s.color);
      if (!fg || !bg || !neutral(bg) || luminance(bg)>.20) continue;
      const interactive=e.closest(labelControl);
      let alpha=fg[3]; const faded=[];
      for(let n=e;n && n!==document.body;n=n.parentElement) {
        const opacity=Number(getComputedStyle(n).opacity);
        if (Number.isFinite(opacity) && opacity<.98) {
          alpha*=opacity;
          if (interactive && opacity>=.35 && (n===interactive || interactive.contains(n))) faded.push(n);
        }
      }
      const visible=composite(fg.slice(0,3).concat(alpha),bg);
      if (alpha<.15 || contrast(visible,bg)>=4.5) continue;
      if (interactive) faded.forEach(n=>n.setAttribute('data-nico-opacity',''));
      let kind='light';
      if (!neutral(fg.slice(0,3)) && fg[1]>fg[0]*1.18 && fg[1]>fg[2]*1.10) kind='green';
      else if (!neutral(fg.slice(0,3)) && fg[0]>fg[1]*1.18 && fg[0]>fg[2]*.94) kind='red';
      else if (!neutral(fg.slice(0,3)) && fg[2]>fg[1]*1.15 && fg[2]>fg[0]*1.15) kind='blue';
      if (!e.hasAttribute('data-nico-fg')) e.setAttribute('data-nico-fg',kind);
    }
  }

  // Local-only diagnostic: no page content, account data, URLs or network calls.
  let armed=false;
  function ensureInspector() {
    if (!document.body || blocked() || document.querySelector('[data-nico-inspector]')) return;
    const host=document.createElement('div');
    host.setAttribute('data-nico-inspector','');
    host.style.cssText='all:initial!important;position:fixed!important;z-index:2147483647!important;bottom:74px!important;right:10px!important;max-width:96vw!important;';
    const shadow=host.attachShadow({mode:'open'});
    shadow.innerHTML='<style>:host{color-scheme:dark}button{background:#242424;color:#fff;border:1px solid #888;border-radius:10px;padding:8px;font:12px sans-serif}pre{box-sizing:border-box;white-space:pre-wrap;overflow-wrap:anywhere;max-height:58vh;overflow:auto;width:min(94vw,420px);background:#111;color:#fff;border:1px solid #888;border-radius:8px;padding:10px;font:11px/1.3 monospace;margin:4px 0}</style><button id="pick">AMOLED · Diagnostic</button><button id="close" hidden>Fermer</button><pre hidden></pre>';
    const pick=shadow.querySelector('#pick'), close=shadow.querySelector('#close'), panel=shadow.querySelector('pre');
    function clear(){armed=false;panel.hidden=true;close.hidden=true;pick.textContent='AMOLED · Diagnostic';}
    close.addEventListener('click',clear);
    pick.addEventListener('click',()=>{armed=true;panel.hidden=true;close.hidden=false;pick.textContent='Touchez un titre sombre';});
    document.addEventListener('click',function inspect(ev){
      if(!host.isConnected){document.removeEventListener('click',inspect,true);return;}
      if(!armed||blocked()||ev.composedPath().includes(host))return;
      armed=false;ev.preventDefault();ev.stopImmediatePropagation();
      const p=performance.getEntriesByType('paint').map(x=>x.name+': '+Math.round(x.startTime)+'ms').join(', ');
      const out=['V0.5 | injection: '+startedAt+'ms',p||'Paint timing indisponible'];
      let e=ev.composedPath().find(x=>x instanceof Element);
      for(let i=0;e&&i<6;i++){
        const s=getComputedStyle(e);
        const cls=(e.getAttribute('class')||'').split(/\s+/).slice(0,3).join('.').slice(0,80);
        out.push(e.tagName+(cls?'.'+cls:'')+(e.getRootNode() instanceof ShadowRoot?' [shadow]':''));
        out.push('fg '+s.color+' / fill '+s.webkitTextFillColor+' / opacity '+s.opacity);
        out.push('bg '+s.backgroundColor+' / '+(s.backgroundImage==='none'?'none':'image')+' / border '+s.borderTopColor);
        out.push('patch bg='+ (e.getAttribute('data-nico-bg')||'-')+' fg='+(e.getAttribute('data-nico-fg')||'-'));
        const r=e.getRootNode();e=e.parentElement || (r instanceof ShadowRoot?r.host:null);
      }
      panel.textContent=out.join('\n');panel.hidden=false;close.hidden=false;pick.textContent='Inspecter un autre titre';
    },true);
    document.body.appendChild(host);
  }

  update();
  ensureInspector();
  new MutationObserver(records=>{
    const changed=new Set();
    for (const r of records) {
      if (r.type==='attributes' && r.target instanceof Element) {
        changed.add(r.target);
        r.target.querySelectorAll('*').forEach(e=>changed.add(e));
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
    ensureInspector();
  }).observe(document,{childList:true,subtree:true,attributes:true,attributeFilter:['class','style','type','aria-selected','aria-pressed','aria-disabled','disabled','hidden']});
  let path=location.href;
  setInterval(()=>{if(location.href!==path){path=location.href;update();ensureInspector();}},250);
})();
""".trimIndent()

private fun smaliString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

@Suppress("unused")
val cdiscountAmoledPatch = patch(
    name = "Cdiscount AMOLED v0.5 (diagnostic)",
    description = "Use the existing WebView fallback and darken browsing pages. Early document-start theme with local visual diagnostics. v0.5.",
    default = false
) {
    compatibleWith(target)
    extendWith("extensions/extension.mpe")
    execute {
        // Verified in the supplied 4.40.0-twa DEX. Keep the official fallback feature gate intact.
        val fallback = mutableClassDefBy("Lcdiscount/mobile/service/BootFallbackService;").methods.single {
            it.name == "isFallbackForced" && it.returnType == "Z" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/content/Context;")
        }
        val pageFinished = mutableClassDefBy("Lcdiscount/mobile/boottracking/BootTrackingWebViewClient;").methods.single {
            it.name == "onPageFinished" && it.returnType == "V" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/webkit/WebView;", "Ljava/lang/String;")
        }
        val pageStarted = mutableClassDefBy("Lcdiscount/mobile/boottracking/BootTrackingWebViewClient;").methods.single {
            it.name == "onPageStarted" && it.returnType == "V" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/webkit/WebView;", "Ljava/lang/String;", "Landroid/graphics/Bitmap;")
        }
        val webViewFactory = mutableClassDefBy("Lcom/google/androidbrowserhelper/trusted/WebViewFallbackActivity;").methods.single {
            it.name == "onCreate" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/os/Bundle;")
        }
        val factoryInstructions = webViewFactory.implementation!!.instructions.toList()
        val hookIndex = factoryInstructions.indexOfFirst { ins ->
            val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference
            ref?.definingClass == "Landroid/webkit/WebView;" && ref.name == "setWebViewClient"
        }
        check(hookIndex >= 0) { "WebView creation hook not found" }
        val webViewRegister = (factoryInstructions[hookIndex] as FiveRegisterInstruction).registerC
        webViewFactory.addInstructions(hookIndex + 1, """
            const-string t0, ${smaliString(script)}
            invoke-static {v$webViewRegister, t0}, Lnico/amoled/DocumentStart;->install(Landroid/webkit/WebView;Ljava/lang/String;)V
        """.trimIndent())
        fallback.returnEarly(true)
        pageStarted.addInstructions(0, """
            if-eqz p1, :done
            const t0, -0x1000000
            invoke-virtual {p1, t0}, Landroid/webkit/WebView;->setBackgroundColor(I)V
            :done
            nop
        """.trimIndent())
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
