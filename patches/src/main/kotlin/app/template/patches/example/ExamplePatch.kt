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
  if (window.__nicoAmoledV20) return;
  window.__nicoAmoledV20 = true;
  const began=Math.round(performance.now());
  const stats={suspensions:0,hidden:0,isolated:0,styleLost:0,white:0,searchWhite:0};
  const events=[];
  function note(message){events.push(Math.round(performance.now())+'ms '+message);if(events.length>12)events.shift();}
  const style = document.createElement('style');
  style.id = 'nico-amoled-v20';
  style.textContent = [
    'html,body{background-color:#000!important;color:#eee!important;color-scheme:dark!important}',
    'html body [data-nico-bg="base"]{background-color:#000!important;transition:none!important}',
    'html body [data-nico-photo]{border-radius:12px!important}',
    'html body [data-nico-promobg~="tl"]{border-top-left-radius:12px!important}',
    'html body [data-nico-promobg~="tr"]{border-top-right-radius:12px!important}',
    'html body [data-nico-promobg~="bl"]{border-bottom-left-radius:12px!important}',
    'html body [data-nico-promobg~="br"]{border-bottom-right-radius:12px!important}',
    'html body [data-nico-bg="card"]{background-color:#121212!important;transition:none!important}',
    'html body [data-nico-bg="soft-blue"]{background-color:#1a2339!important;transition:none!important}',
    'html body [data-nico-bg="soft-warm"]{background-color:#292512!important;transition:none!important}',
    'html body [data-nico-bg="soft-green"]{background-color:#142925!important;transition:none!important}',
    'html body [data-nico-quiet-link]:is(:hover,:focus,:active){background-color:#1a2339!important;transition:none!important}',
    'html body [data-nico-fg="ink"]{color:#202a33!important}',
    'html body [data-nico-fg="inkblue"]{color:#292190!important}',
    'html[data-nico-account] body :where(a,button,[role="button"],[role="menuitem"],[role="tab"]):not([data-nico-private],[data-nico-private] *){-webkit-tap-highlight-color:rgba(125,149,255,.20)!important}',
    'html body [data-nico-flat]{background-image:none!important}',
    'html body [data-nico-fg]{-webkit-text-fill-color:currentColor!important;transition:none!important}',
    'html body [data-nico-opacity]{opacity:1!important}',
    'html body [data-nico-fg="light"]{color:#f2f2f2!important}',
    'html body [data-nico-border]{border-color:#303030!important}',
    'html body input[data-nico-search]{background:#121212!important;color:#fff!important;caret-color:#fff!important}',
    'html body input[data-nico-search]::placeholder{color:#bdbdbd!important;opacity:1}',
    'html body [data-nico-fg="green"]{color:#69d998!important}',
    'html body [data-nico-fg="red"]{color:#ff7097!important}',
    'html body [data-nico-fg="blue"]{color:#b0b0ff!important}',
    ':where([data-nico-private]){color-scheme:light;color:CanvasText}'
  ].join('\n');
  const expectedCSS=style.textContent;

  // Match actual authentication/payment routes, not the "order" host or
  // account/cart names themselves. The official basket route is /basket.html.
  const sensitivePath = /(?:login|logon|logout|logoff|sign[-_]?in|sign[-_]?up|connexion|deconnexion|authenticat|authoriz|oauth|(?:^|[\/._#-])sso(?:[\/._?#-]|$)|captcha|register|registration|inscription|identification|create[-_]?account|forgot|reset[-_]?password|password|mot[-_]?de[-_]?passe|checkout|payment|paiement|payer|3d[-_]?secure|(?:^|[\/._-])3ds(?:[\/._-]|$)|card[-_]?payment|credit[-_]?card|bank[-_]?card|banking|carte[-_]?bancaire|card[-_]?data|card[-_]?number|creditcard|bankcard|creditcarddata|billing)/i;
  const sensitiveHost = /(?:^|\.)(?:auth|authentication|login|secure|checkout|payment|paiement)(?:\.|$)/i;
  const checkoutPath = /(?:^|\/)(?:checkout|tunnel|commande|order|purchase)(?:\/|\.|$)/i;
  function routeIsSensitive(host, pathname, hash, search) {
    // Normalize encoded navigation paths without inspecting any form values.
    let route=pathname+hash;
    try{route=decodeURIComponent(route);}catch(_){}
    if (sensitiveHost.test(host) || sensitivePath.test(route)) return true;
    const params=new URLSearchParams(search);
    for(const key of ['tab','step','stage','page','view','action']) {
      const mode=params.get(key)||'';
      if(/^(?:cards?|carddata|creditcards?|bankcards?|payment(?:data)?|paiement|checkout|billing|login|connexion|password|auth|3ds)$/i.test(mode)) return true;
    }
    const clientHost=host.toLowerCase()==='clients.cdiscount.com';
    const orderHost=host.toLowerCase()==='order.cdiscount.com';
    // The clients host includes order history; order/checkout hosts may
    // also serve purchase steps. Keep unrecognized purchase paths original.
    if (!clientHost && checkoutPath.test(route)) return true;
    if (orderHost && !/^\/(?:account|customer|basket|cart|panier)(?:\/|\.|$)/i.test(pathname)) return true;
    if (orderHost && /^\/(?:basket|cart|panier)\//i.test(pathname) && /(?:delivery|shipping|livraison|address|adresse|confirmation)/i.test(pathname)) return true;
    return false;
  }
  const media = '[data-nico-diagnostic],[data-nico-top],img,picture,svg,video,canvas,iframe,object,embed,script,style,[contenteditable=true]';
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
  function accountPage(host, path) {
    return host.toLowerCase()==='clients.cdiscount.com' ||
      /^\/(?:account|customer|compte|espace[-_]?client|mes[-_]?commandes)(?:[\/.\-]|$)/i.test(path);
  }
  // Pale tints in customer cards and status banners are surfaces, not brand colors.
  // Leave vivid promotional buttons, photos and artwork alone.
  function accountTint(c) {
    if (!c || c[3]<.65) return null;
    const a=c.slice(0,3), [r,g,b]=a;
    if (luminance(a)<.52) return null;
    if (Math.min(...a)<145 || Math.max(...a)-Math.min(...a)>112) return neutral(a)?'card':null;
    if (b>r+12 && b>=g) return 'soft-blue';
    if (r>b+15 && g>b+12) return 'soft-warm';
    if (g>r+10) return 'soft-green';
    return 'card';
  }
  function accountGradient(s) {
    if (!/^(?:repeating-)?(?:linear|radial)-gradient\(/.test(s)) return null;
    const stops=(s.match(/rgba?\([^)]*\)/g)||[]).map(rgba);
    if (stops.length<2) return null;
    const kinds=stops.filter(c=>c&&c[3]>.05).map(accountTint);
    if (!kinds.length || kinds.some(x=>!x)) return null;
    return kinds.find(x=>x!=='card')||'card';
  }
  const surfaces={'base':'#000000','card':'#121212','soft-blue':'#1a2339','soft-warm':'#292512','soft-green':'#142925'};
  const mediaWrapper = e => e.children.length > 0 && Array.from(e.children).every(x=>x.matches('img,picture,svg,video,canvas'));
  // Save the site's original inline declarations; only override visual colors.
  const forcedColors = new Map();
  const forcedSurfaces = new Map();
  const focusForced=new Set();
  function forceSurfaceProperty(e, prop, value) {
    let saved=forcedSurfaces.get(e);
    if (!saved) { saved={}; forcedSurfaces.set(e,saved); }
    const current=e.style.getPropertyValue(prop), priority=e.style.getPropertyPriority(prop);
    const old=saved[prop];
    if (old && old.requested===value && current===old.applied && priority==='important') return;
    if (!old || current!==old.applied || priority!=='important') {
      saved[prop]={value:current,priority,applied:'',requested:''};
    }
    e.style.setProperty(prop,value,'important');
    saved[prop].applied=e.style.getPropertyValue(prop);
    saved[prop].requested=value;
  }
  function restoreSurface(e) {
    const saved=forcedSurfaces.get(e);
    if (!saved) return;
    for (const [prop,old] of Object.entries(saved)) {
      if (e.style.getPropertyValue(prop)!==old.applied || e.style.getPropertyPriority(prop)!=='important') continue;
      if (old.value) e.style.setProperty(prop,old.value,old.priority);
      else e.style.removeProperty(prop);
    }
    forcedSurfaces.delete(e);
  }
  // Restrict aggressive overrides to the neutral backgrounds already identified.
  function stabilizeSurface(e, kind) {
    const s=getComputedStyle(e), c=rgba(s.backgroundColor);
    const target=surfaces[kind]||surfaces.base;
    if (c && c[3]>.3 && ((neutral(c.slice(0,3)) && luminance(c.slice(0,3))>.03) ||
        (accountPage(location.hostname,location.pathname) && accountTint(c)))) {
      forceSurfaceProperty(e,'background-color',target);
    }
    if (e.hasAttribute('data-nico-flat') && (neutralGradient(s.backgroundImage) ||
        (accountPage(location.hostname,location.pathname) && accountGradient(s.backgroundImage)))) {
      forceSurfaceProperty(e,'background-image','none');
    }

  }
  const foregrounds = {light:'#f2f2f2',blue:'#b0b0ff',green:'#69d998',red:'#ff7097',ink:'#202a33',inkblue:'#292190'};
  const properties = ['color','-webkit-text-fill-color'];
  function forceColor(e, color) {
    let saved=forcedColors.get(e);
    if (!saved) { saved={}; forcedColors.set(e,saved); }
    for (const prop of properties) {
      const current=e.style.getPropertyValue(prop), priority=e.style.getPropertyPriority(prop);
      const old=saved[prop];
      if (old && old.requested===color && current===old.applied && priority==='important') continue;
      if (!old || current!==old.applied || priority!=='important') {
        saved[prop]={value:current,priority,applied:'',requested:''};
      }
      // CSSOM canonicalizes hex colors to rgb(); compare the actual declaration.
      e.style.setProperty(prop,color,'important');
      saved[prop].applied=e.style.getPropertyValue(prop);
      saved[prop].requested=color;
    }
  }
  function restoreColor(e) {
    const saved=forcedColors.get(e);
    if (!saved) return;
    for (const prop of properties) {
      const old=saved[prop];
      if (e.style.getPropertyValue(prop)!==old.applied || e.style.getPropertyPriority(prop)!=='important') continue;
      if (old.value) e.style.setProperty(prop,old.value,old.priority);
      else e.style.removeProperty(prop);
    }
    forcedColors.delete(e);
  }
  const markers=['data-nico-bg','data-nico-fg','data-nico-border','data-nico-search','data-nico-flat','data-nico-opacity','data-nico-quiet-link','data-nico-photo','data-nico-promobg'];
  const markedSelector=markers.map(k=>'['+k+']').join(',');
  function clearElement(e) {
    restoreColor(e);restoreSurface(e);focusForced.delete(e);
    markers.forEach(k=>e.removeAttribute(k));
  }
  // Web components may paint their card backgrounds inside open shadow
  // roots. Document selectors and MutationObservers do not cross that boundary.
  // Never hook attachShadow or try to access closed/third-party frames.
  const shadowRecords=new Map();
  const shadowCSS=expectedCSS.split('\n')
    .filter(rule=>rule.startsWith('html body '))
    .map(rule=>rule.slice('html body '.length)).join('\n')+
    '\n:where(a,button,[role="button"],[role="menuitem"],[role="tab"]){-webkit-tap-highlight-color:rgba(125,149,255,.20)!important}';
  function composedParent(e) {
    return e.assignedSlot || e.parentElement || e.getRootNode()?.host || null;
  }
  function inComposedTree(e, root) {
    for(let n=e;n instanceof Element;n=composedParent(n)) if(n===root) return true;
    return false;
  }
  function composedMedia(e) {
    for(let n=e;n instanceof Element;n=composedParent(n)) if(n.matches(media))return true;
    return false;
  }
  function discoverOpenRoots(elements) {
    const found=new Set();
    if(elements) for(const root of shadowRecords.keys()) if(root.host.isConnected)found.add(root);
    const visited=new Set();
    function visit(e) {
      if(!(e instanceof Element)||visited.has(e)||!e.isConnected)return;
      const root=e.shadowRoot;
      if(!root||composedMedia(e))return;
      visited.add(e);
      found.add(root);
      root.querySelectorAll('*').forEach(visit);
    }
    if(elements) Array.from(elements).forEach(visit);
    else document.querySelectorAll('body *').forEach(visit);
    return found;
  }
  function clearShadow(root, record) {
    record.sheet.remove();
    root.querySelectorAll(markedSelector).forEach(clearElement);
  }
  function disconnectShadows() {
    for(const [root,record] of shadowRecords) {
      record.observer.disconnect();root.removeEventListener('load',photoLoaded,true);root.removeEventListener('scroll',rememberScroller,true);clearShadow(root,record);
      root.querySelectorAll('[data-nico-private]').forEach(e=>e.removeAttribute('data-nico-private'));
      root.host.removeAttribute('data-nico-private');
    }
    shadowRecords.clear();
  }
  function syncShadows(roots) {
    for(const [root,record] of shadowRecords) if(!roots.has(root)||!root.host.isConnected) {
      record.observer.disconnect();root.removeEventListener('load',photoLoaded,true);root.removeEventListener('scroll',rememberScroller,true);clearShadow(root,record);shadowRecords.delete(root);
    }
    for(const root of roots) {
      let record=shadowRecords.get(root);
      if(!record) {
        const sheet=document.createElement('style');
        sheet.textContent=shadowCSS;
        let pending=false;
        const observer=new MutationObserver(records=>{
          if(records.every(r=>r.target===sheet || (r.type==='childList' &&
              Array.from(r.addedNodes).concat(Array.from(r.removedNodes)).every(n=>n===sheet))))return;
          if(pending)return;
          pending=true;
          requestAnimationFrame(()=>{
            pending=false;
            if(!root.host.isConnected || !shadowRecords.has(root))return;
            update(new Set([root.host,...root.querySelectorAll('*'),...root.host.querySelectorAll('*')]));
          });
        });
        record={sheet,observer};
        shadowRecords.set(root,record);
        root.addEventListener('load',photoLoaded,true);
        root.addEventListener('scroll',rememberScroller,{capture:true,passive:true});
        observer.observe(root,{childList:true,subtree:true,characterData:true,attributes:true,
          attributeFilter:['class','style','type','autocomplete','role','aria-modal','aria-selected','aria-pressed','aria-current','aria-expanded','aria-disabled','disabled','hidden']});
      }
      if(protectedElement(root.host)) {
        clearShadow(root,record);
      } else {
        if(!record.sheet.isConnected)root.appendChild(record.sheet);
        if(record.sheet.textContent!==shadowCSS)record.sheet.textContent=shadowCSS;
      }
    }
  }
  const cleanup = () => {
    disconnectShadows();
    style.remove();
    document.documentElement?.removeAttribute('data-nico-account');
    document.querySelector('[data-nico-diagnostic]')?.remove();
    removeTopButton();
    document.querySelectorAll('[data-nico-private]').forEach(e=>e.removeAttribute('data-nico-private'));
    protectedRoots=[];hiddenPresent=false;visiblePresent=false;
    for (const e of Array.from(forcedColors.keys())) restoreColor(e);
    for (const e of Array.from(forcedSurfaces.keys())) restoreSurface(e);
    focusForced.clear();
    document.querySelectorAll(markedSelector).forEach(e=>markers.forEach(k=>e.removeAttribute(k)));
  };
  const privateInputs='input[type="password"],input[autocomplete*="password"],input[autocomplete*="cc-"],input[autocomplete~="one-time-code"],input[autocomplete~="webauthn"]';
  let protectedRoots=[], hiddenPresent=false, visiblePresent=false;
  function visibleField(e) {
    const rect=e.getBoundingClientRect();
    if (!rect.width || !rect.height || rect.bottom<=0 || rect.right<=0 ||
        rect.top>=window.innerHeight || rect.left>=window.innerWidth) return false;
    for(let n=e;n instanceof Element;n=n.parentElement) {
      const cs=getComputedStyle(n);
      if (cs.display==='none' || cs.visibility==='hidden' || cs.visibility==='collapse' || Number(cs.opacity)===0) return false;
    }
    return true;
  }
  function blockReason() {
    if (routeIsSensitive(location.hostname,location.pathname,location.hash,location.search)) return 'route sensible';
    // A product page may transiently mount a financing/login component.
    // Isolate its subtree rather than turning off the entire page theme.
    return '';
  }
  function blocked() { return !!blockReason(); }
  function refreshProtectedRoots(openRoots) {
    const fields=Array.from(document.querySelectorAll(privateInputs));
    const shadowHosts=[];
    for(const root of openRoots||[]) {
      const inner=Array.from(root.querySelectorAll(privateInputs));
      if(inner.length) {fields.push(...inner);shadowHosts.push(root.host);}
    }
    const previous=protectedRoots;
    const rootFor=e=>{
      const root=e.closest('dialog,[role="dialog"],[aria-modal="true"]') || e.closest('form') || e.parentElement || e;
      return root===document.body || root===document.documentElement ? e : root;
    };
    protectedRoots=Array.from(new Set([...fields.map(rootFor),...shadowHosts]));
    const hasVisible=fields.some(visibleField);
    const hasHidden=fields.length>0 && !hasVisible;
    if(hasHidden && !hiddenPresent){stats.hidden++;note('formulaire masque isole');}
    if(hasVisible && !visiblePresent){stats.isolated++;note('champ visible isole; theme conserve');}
    hiddenPresent=hasHidden;visiblePresent=hasVisible;
    const released=[];
    for(const root of previous) {
      if (!protectedRoots.includes(root)) {
        root.removeAttribute('data-nico-private');
        if(root.isConnected){released.push(root,...root.querySelectorAll('*'));}
      }
    }
    for(const root of protectedRoots) {
      if(!root.hasAttribute('data-nico-private')) root.setAttribute('data-nico-private','');
      clearElement(root);
      root.querySelectorAll(markedSelector).forEach(clearElement);
    }
    return released;
  }
  function protectedElement(e) {return protectedRoots.some(root=>root===e || root.contains(e) || inComposedTree(e,root));}
  let themed = false;
  const control = 'button,[role="button"],[role="tab"],[role="option"],[role="radio"]';
  // A transparent navigation row on a dark neutral surface may acquire
  // a pale :hover/:focus background without a DOM mutation.
  const quietLink='a,[role="menuitem"],[role="link"]';
  function quietSurface(color, parent, image) {
    return !!color && color[3]<=.05 && image==='none' && !!parent &&
      luminance(parent)<.13 && neutral(parent);
  }
  // Cosmetic only: select large, roughly rectangular raster photos. Preserve
  // existing rounded artwork, logos, icons, wide banners and form content.
  const photoMarker='data-nico-photo';
  const notPhoto='header,nav,footer,[role="banner"],[role="navigation"],[role="contentinfo"],form,dialog,[role="dialog"],[aria-modal="true"],[data-nico-private],[data-nico-diagnostic],[class*="logo" i],[id*="logo" i],[class*="avatar" i],[class*="icon" i],[class*="badge" i],[class*="pictogram" i],[class*="payment" i]';
  const photoFrames=new WeakMap();
  function photoDimensions(w,h) {
    return w>=56&&h>=56&&w/h>=.48&&w/h<=2.1;
  }
  function photoExcluded(e) {
    for(let n=e;n instanceof Element;n=composedParent(n)) if(n.matches(notPhoto))return true;
    return protectedElement(e);
  }
  function squareCorners(e) {
    const cs=getComputedStyle(e);
    return [cs.borderTopLeftRadius,cs.borderTopRightRadius,cs.borderBottomLeftRadius,cs.borderBottomRightRadius].every(x=>/^0(?:px|%)?(?: 0(?:px|%)?)?$/.test(x||''));
  }
  function roundPhoto(e) {
    if(!(e instanceof Element)||!e.matches('img')||!e.isConnected)return;
    const rect=e.getBoundingClientRect();
    const eligible=!blocked()&&!photoExcluded(e)&&photoDimensions(rect.width,rect.height)&&
      (e.hasAttribute(photoMarker)||squareCorners(e));
    const previous=photoFrames.get(e)||[];
    if(!eligible) {
      e.removeAttribute(photoMarker);
      previous.forEach(n=>n.removeAttribute(photoMarker));
      photoFrames.delete(e);return;
    }
    e.setAttribute(photoMarker,'');
    // Match a media-only frame of the same size, if it has square corners.
    // No overflow clipping, sizing changes or changes to the image itself.
    const frames=[];
    let child=e;
    for(let depth=0;depth<2;depth++) {
      const parent=child.parentElement;
      if(!parent||!parent.matches('picture,div,span,figure')||photoExcluded(parent))break;
      const onlyMedia=Array.from(parent.children).every(n=>n===child || (parent.matches('picture')&&n.matches('source')));
      if(!onlyMedia)break;
      const box=parent.getBoundingClientRect();
      if(Math.abs(box.width-rect.width)>2||Math.abs(box.height-rect.height)>2||Math.abs(box.left-rect.left)>2||Math.abs(box.top-rect.top)>2)break;
      if(parent.hasAttribute(photoMarker)||squareCorners(parent)){parent.setAttribute(photoMarker,'');frames.push(parent);}
      child=parent;
    }
    previous.filter(n=>!frames.includes(n)).forEach(n=>n.removeAttribute(photoMarker));
    photoFrames.set(e,frames);
  }
  // Some editorial cards are DIVs with URL-backed CSS backgrounds, not
  // IMG elements. Round the painted surface, preserving the artwork.
  const promoBgMarker='data-nico-promobg';
  function promoDimensions(w,h,viewportHeight) {
    return w>=160&&h>=100&&h<=Math.max(500,viewportHeight*1.15)&&w/h>=.46&&w/h<=3.5;
  }
  const promoCorners={tl:'border-top-left-radius',tr:'border-top-right-radius',bl:'border-bottom-left-radius',br:'border-bottom-right-radius'};
  function promoExcluded(e) {
    // Exclude the actual icon/logo, but an unrelated ancestor class name
    // must not suppress a whole editorial card.
    if(e.matches('[class*="logo" i],[id*="logo" i],[class*="avatar" i],[class*="icon" i],[class*="badge" i],[class*="pictogram" i]'))return true;
    for(let n=e;n instanceof Element;n=composedParent(n)) {
      if(n.matches('header,nav,footer,[role="banner"],[role="navigation"],[role="contentinfo"],form,dialog,[role="dialog"],[aria-modal="true"],[data-nico-private],[data-nico-diagnostic],[data-nico-top]'))return true;
    }
    return protectedElement(e);
  }
  function smallPromoCorner(value) {
    // Preserve large and percentage-based shapes. Harmonize square or
    // slightly rounded editorial surfaces to the photo radius.
    return /^(?:0|[0-9]+(?:\.[0-9]+)?px)(?: (?:0|[0-9]+(?:\.[0-9]+)?px))?$/.test(value||'') &&
      value.split(' ').every(v=>parseFloat(v)<12);
  }
  function clearPromo(e) {
    e.removeAttribute(promoBgMarker);
    const saved=forcedSurfaces.get(e);
    if(!saved)return;
    for(const prop of Object.values(promoCorners)) {
      const old=saved[prop];
      if(!old)continue;
      if(e.style.getPropertyValue(prop)===old.applied&&e.style.getPropertyPriority(prop)==='important') {
        if(old.value)e.style.setProperty(prop,old.value,old.priority);
        else e.style.removeProperty(prop);
      }
      delete saved[prop];
    }
    if(!Object.keys(saved).length)forcedSurfaces.delete(e);
  }
  function roundPromoBackground(e,cs) {
    const marked=e.hasAttribute(promoBgMarker);
    if(!e.matches('div,section,article,a')||!/(?:url|image-set)\(/i.test(cs.backgroundImage||'')) {
      if(marked)clearPromo(e);
      return;
    }
    const rect=e.getBoundingClientRect();
    const eligible=!promoExcluded(e)&&!['fixed','sticky'].includes(cs.position)&&
      promoDimensions(rect.width,rect.height,window.innerHeight);
    if(!eligible){if(marked)clearPromo(e);return;}
    const current=(e.getAttribute(promoBgMarker)||'').split(' ').filter(k=>Object.hasOwn(promoCorners,k));
    for(const [key,prop] of Object.entries(promoCorners)) {
      if(smallPromoCorner(cs.getPropertyValue(prop))&&!current.includes(key))current.push(key);
    }
    if(!current.length)return;
    const mark=current.join(' ');
    if(e.getAttribute(promoBgMarker)!==mark)e.setAttribute(promoBgMarker,mark);
    // If a site-specific important rule overrides our sheet, use the same
    // reversible inline mechanism as the existing visual corrections.
    const resolved=getComputedStyle(e);
    for(const key of current) {
      const prop=promoCorners[key];
      if(smallPromoCorner(resolved.getPropertyValue(prop)))forceSurfaceProperty(e,prop,'12px');
    }
  }
  function photoLoaded(event) {
    if(themed&&!blocked()&&event.target instanceof Element&&event.target.matches('img'))roundPhoto(event.target);
  }
  function update(elements) {
    if (!document.documentElement) return;
    const reason=blockReason();
    if (reason) {
      if (themed || style.isConnected) {
        stats.suspensions++;note('theme suspendu: '+reason);
        cleanup(); themed=false;
      }
      return;
    }
    const account=accountPage(location.hostname,location.pathname);
    if(themed && account!==document.documentElement.hasAttribute('data-nico-account')) {
      cleanup();themed=false;
    }
    if(account) document.documentElement.setAttribute('data-nico-account','');
    else document.documentElement.removeAttribute('data-nico-account');
    const openRoots=account?discoverOpenRoots((!themed||!style.isConnected)?null:elements):new Set();
    const released=refreshProtectedRoots(openRoots);
    if(account)syncShadows(openRoots);
    else if(shadowRecords.size)disconnectShadows();
    const recovered=!style.isConnected;
    if (recovered && themed) {stats.styleLost++;note('feuille de style retiree');}
    if (recovered) (document.head||document.documentElement).appendChild(style);
    if (style.textContent!==expectedCSS) {style.textContent=expectedCSS;stats.styleLost++;note('contenu CSS restaure');}
    if (style.sheet?.disabled) {style.sheet.disabled=false;stats.styleLost++;note('feuille de style reactivee');}
    // Keep the document's own backing black even if a later sheet sets it white.
    stabilizeSurface(document.documentElement,'base');
    if (document.body) stabilizeSurface(document.body,'base');
    if (!document.body) return;
    const first = !themed || recovered;
    themed = true;
    for (const e of forcedColors.keys()) if (!e.isConnected) { restoreColor(e); }
    for (const e of forcedSurfaces.keys()) if (!e.isConnected) { restoreSurface(e);focusForced.delete(e); }
    const candidates=first||!elements?Array.from(document.querySelectorAll('body *')):Array.from(new Set([...elements,...released]));
    // Include internals of every newly discovered component and of the
    // shadow roots touched by this scan; not the unrelated browsing page.
    if(account) {
      const touched=new Set(candidates), touchedRoots=new Set(candidates.map(e=>e.getRootNode()));
      for(const root of openRoots) {
        if(protectedElement(root.host))continue;
        if(first||!elements||touched.has(root.host)||touchedRoots.has(root)) {
          for(const e of root.querySelectorAll('*')){candidates.push(e);touched.add(e);}
        }
      }
    }
    for(const e of new Set(candidates)) {
      if(e.matches('img'))roundPhoto(e);
      else if(e.hasAttribute(photoMarker)&&!e.querySelector('img'))e.removeAttribute(photoMarker);
    }
    const all=Array.from(new Set(candidates)).filter(e=>e.isConnected && !protectedElement(e) &&
      !(account?composedMedia(e):e.closest(media)) && e!==document.body && e!==document.documentElement);
    // Keep saturated colors (brand header, prices, promotional artwork).
    const viewport = window.innerWidth;
    for (const e of all) {
      if (e.matches('input[type="search"],input[role="searchbox"],input[type="text"],input:not([type])') &&
          !e.matches(privateInputs)) {
        if (!e.hasAttribute('data-nico-search')) e.setAttribute('data-nico-search','');
        stabilizeSurface(e,'card');
      }
      const isQuiet=account && e.hasAttribute('data-nico-quiet-link');
      const focused=isQuiet && e.matches(':hover,:focus,:active');
      if(focusForced.has(e) && !focused){restoreSurface(e);focusForced.delete(e);}
      if(focused) {
        // CSS handles ordinary pseudo-class changes before paint. Use
        // a reversible inline fallback only if a site rule still wins.
        const color=rgba(getComputedStyle(e).backgroundColor);
        if(accountTint(color)) {
          forceSurfaceProperty(e,'background-color',surfaces['soft-blue']);
          focusForced.add(e);
        }
        // Do not turn a temporary focus background into a permanent card.
        continue;
      }
      const s = getComputedStyle(e);
      roundPromoBackground(e,s);
      const bg = rgb(s.backgroundColor);
      const translucent=rgba(s.backgroundColor);
      const fullWidth = e.clientWidth >= viewport * .88;
      const brightWash = fullWidth && translucent && translucent[3]>.65 &&
        neutral(translucent.slice(0,3)) && luminance(translucent.slice(0,3))>.65;
      const flat = neutralGradient(s.backgroundImage);
      const tint=account && !mediaWrapper(e) && !e.matches('input,textarea,select') ?
        accountTint(translucent)||accountGradient(s.backgroundImage) : null;
      // Account cards can have decorative images over pale background colors.
      // Keep those images; only replace a gradient if all visible stops are pale.
      if(tint && (!e.hasAttribute('data-nico-bg') || tint!=='card')) {
        e.setAttribute('data-nico-bg',tint);
        if(accountGradient(s.backgroundImage)) e.setAttribute('data-nico-flat','');
      }
      if (((neutral(bg) || brightWash) && s.backgroundImage==='none' || flat) && !mediaWrapper(e) && !e.hasAttribute('data-nico-bg') && !e.matches('input,textarea,select')) {
        const surface = /^(MAIN|HEADER|FOOTER|NAV|SECTION)$/.test(e.tagName) || fullWidth || (bg && Math.max(...bg)<=32);
        e.setAttribute('data-nico-bg',surface?'base':'card');
        if (flat) e.setAttribute('data-nico-flat','');
      }
      const marked=e.getAttribute('data-nico-bg');
      if (marked) stabilizeSurface(e,marked);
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
        else { const parent=bgOf(account?composedParent(e):e.parentElement); if (parent) bg=c?composite(c,parent):parent; }
      } else if (account && c && c[3]>=.98 && !mediaWrapper(e)) {
        // Decorative card art must not make its declared surface unknowable.
        bg=c.slice(0,3);
      } else if (e.closest(control)) {
        const parent=bgOf(account?composedParent(e):e.parentElement);
        if (parent) bg=c?composite(c,parent):parent;
      }
      backgrounds.set(e,bg);
      return bg;
    }
    const labelControl = control+',a,label,[role="link"],[role="menuitem"],[role="checkbox"]';
    for (const e of all) {
      if (e.matches('input,textarea,select') || e.closest('[disabled],[aria-disabled="true"]')) {
        restoreColor(e);
        e.removeAttribute('data-nico-fg');
        continue;
      }
      if(account && e.matches(quietLink) && !e.closest('[disabled],[aria-disabled="true"]')) {
        const q=getComputedStyle(e);
        const quiet=quietSurface(rgba(q.backgroundColor),bgOf(composedParent(e)),q.backgroundImage);
        if(quiet)e.setAttribute('data-nico-quiet-link','');
        else if(!e.matches(':hover,:focus,:active'))e.removeAttribute('data-nico-quiet-link');
      }
      const leaf=Array.from(e.childNodes).some(n=>n.nodeType===3 && n.length>0);
      if (!leaf) continue;
      const s=getComputedStyle(e), bg=bgOf(e);
      let fg=rgba(s.webkitTextFillColor)||rgba(s.color);
      if(account && bg && luminance(bg)>.52 && accountTint(bg.concat(1))) {
        // If a remaining light surface cannot be safely darkened, restore
        // the site's foreground and use dark ink only when contrast still fails.
        const wasInk=e.matches('[data-nico-fg="ink"],[data-nico-fg="inkblue"]');
        if(wasInk && fg && contrast(composite(fg,bg),bg)>=4.5) continue;
        if(!wasInk) {restoreColor(e);e.removeAttribute('data-nico-fg');}
        const original=getComputedStyle(e);
        fg=rgba(original.webkitTextFillColor)||rgba(original.color);
        if(fg && contrast(composite(fg,bg),bg)<4.5) {
          const kind=fg[2]>fg[0]+20 && fg[2]>fg[1]+20?'inkblue':'ink';
          e.setAttribute('data-nico-fg',kind);forceColor(e,foregrounds[kind]);
        }
        continue;
      }
      if(account && e.matches('[data-nico-fg="ink"],[data-nico-fg="inkblue"]')) {
        restoreColor(e);e.removeAttribute('data-nico-fg');
        const original=getComputedStyle(e);fg=rgba(original.webkitTextFillColor)||rgba(original.color);
      }
      if (!fg || !bg || (!neutral(bg) && !(account && luminance(bg)<.13)) || luminance(bg)>.20) {
        if (forcedColors.has(e)) { restoreColor(e); e.removeAttribute('data-nico-fg'); }
        continue;
      }
      // Verified on a Galaxy S23: c-tabs__control is marked light but the
      // site's important rule wins. Target the component, never its label.
      const pill=e.closest('.c-tabs--pills .c-tabs__control');
      if (pill) {
        const ps=getComputedStyle(pill), border=rgb(ps.borderTopColor);
        const selected=pill.matches('[aria-selected="true"],[aria-pressed="true"],[aria-current="true"],.is-active,.active') ||
          !!pill.parentElement?.matches('.is-active,.active,[aria-selected="true"]') ||
          (border && border[2]>border[0]+30 && border[2]>border[1]+30);
        const kind=selected?'blue':'light';
        if (e.getAttribute('data-nico-fg')!==kind) e.setAttribute('data-nico-fg',kind);
        forceColor(e,foregrounds[kind]);
        continue;
      }
      const interactive=e.closest(labelControl);
      let alpha=fg[3]; const faded=[];
      for(let n=e;n && n!==document.body;n=account?composedParent(n):n.parentElement) {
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
      // The site's own high-specificity !important declarations can still
      // win against our stylesheet. Confirm the result before overriding.
      const resolved=getComputedStyle(e);
      const actual=rgba(resolved.webkitTextFillColor)||rgba(resolved.color);
      if (actual && contrast(composite(actual,bg),bg)<4.5) {
        forceColor(e,foregrounds[e.getAttribute('data-nico-fg')]||foregrounds.light);
      }
    }
    scheduleTop();
  }

  // A local, accessible scroll-to-top control. It does not navigate,
  // change URL/history or read page text. Only the main vertical scroller
  // is used; horizontal carousels and small nested lists are ignored.
  let topHost=null, activeScroller=null, topPending=false;
  function topThreshold(height) {
    return Math.max(360,Math.min(600,height*.75));
  }
  function scrollViewportFits(w,h,vw,vh) {
    return w>=vw*.65&&h>=vh*.45;
  }
  function mainScroller(e) {
    if(!(e instanceof Element)||!e.isConnected||protectedElement(e)||composedMedia(e))return false;
    for(let n=e;n instanceof Element;n=composedParent(n)) {
      if(n.matches('dialog,[role="dialog"],[aria-modal="true"],form,[data-nico-private]'))return false;
    }
    const rect=e.getBoundingClientRect();
    const cs=getComputedStyle(e);
    return /^(auto|scroll|overlay)$/.test(cs.overflowY)&&
      e.scrollHeight-e.clientHeight>=topThreshold(window.innerHeight)&&
      scrollViewportFits(rect.width,rect.height,window.innerWidth,window.innerHeight);
  }
  function chooseTopScroller(primary,active,threshold,activeEligible) {
    if(activeEligible&&active&&active!==primary&&active.scrollTop>=threshold)return active;
    if(primary&&primary.scrollTop>=threshold)return primary;
    return null;
  }
  function scrollDestination() {
    const primary=document.scrollingElement||document.documentElement;
    return chooseTopScroller(primary,activeScroller,topThreshold(window.innerHeight),mainScroller(activeScroller));
  }
  function rememberScroller(event) {
    const e=event.target;
    if(e===document||e===window||e===document.scrollingElement)activeScroller=null;
    else if(mainScroller(e))activeScroller=e;
    scheduleTop();
  }
  function removeTopButton() {
    if(topHost)topHost.remove();
    topHost=null;activeScroller=null;
  }
  function topBlocked() {
    if(!themed||blocked()||document.hidden||visiblePresent||!document.body)return true;
    const active=document.activeElement;
    if(active?.matches('input,textarea,select,[contenteditable=true]'))return true;
    const inspector=document.querySelector('[data-nico-diagnostic]')?.shadowRoot?.querySelector('#inspect');
    if(inspector&&!inspector.hidden)return true;
    // Do not float over an active dialog, including non-payment dialogs.
    return Array.from(document.querySelectorAll('dialog[open],[aria-modal="true"]')).some(e=>{
      const r=e.getBoundingClientRect(),s=getComputedStyle(e);
      return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none'&&Number(s.opacity)>0;
    });
  }
  function ensureTopButton() {
    if(topHost?.isConnected)return topHost.shadowRoot.querySelector('button');
    const host=document.createElement('div');
    host.setAttribute('data-nico-top','');
    host.style.cssText='all:initial!important;position:fixed!important;right:14px!important;bottom:calc(132px + env(safe-area-inset-bottom, 0px))!important;z-index:2147483600!important;pointer-events:none!important;';
    const shadow=host.attachShadow({mode:'open'});
    shadow.innerHTML='<style>button{box-sizing:border-box;pointer-events:auto;display:grid;place-items:center;width:48px;height:48px;padding:0;border:1px solid #827dff;border-radius:50%;background:#3831f5;color:#fff;box-shadow:0 3px 12px #0008;font:700 28px/1 system-ui,sans-serif;cursor:pointer;-webkit-tap-highlight-color:transparent}button:active{background:#2821bc}button:focus-visible{outline:2px solid #fff;outline-offset:3px}button[hidden]{display:none!important}</style><button type="button" aria-label="Retour en haut" title="Retour en haut" hidden><svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20V4m-7 7 7-7 7 7"/></svg></button>';
    const button=shadow.querySelector('button');
    button.addEventListener('click',event=>{
      event.stopPropagation();
      if(topBlocked())return;
      const target=scrollDestination();
      if(!target)return;
      const behavior=window.matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth';
      try {
        if(target===document.scrollingElement||target===document.documentElement)
          window.scrollTo({top:0,behavior});
        else target.scrollTo({top:0,behavior});
      } catch(_) {
        target.scrollTop=0;
      }
      scheduleTop();
    });
    topHost=host;document.body.appendChild(host);
    return button;
  }
  function refreshTopButton() {
    topPending=false;
    const show=!topBlocked()&&!!scrollDestination();
    if(!show) {
      const button=topHost?.shadowRoot?.querySelector('button');
      if(button)button.hidden=true;
      return;
    }
    ensureTopButton().hidden=false;
  }
  function scheduleTop() {
    if(topPending)return;
    topPending=true;requestAnimationFrame(refreshTopButton);
  }

  // Local, opt-in CSS inspector. Never read page text, class/ID or input values.
  // Never output image URLs, customer data or network traffic.
  function diagnosticColor(s) {
    const value=String(s||'').trim();
    if(/^(?:rgba?|hsla?|hwb|lab|lch|oklab|oklch|color)\([a-z0-9., /%+-]+\)$/i.test(value)) return value;
    if(/^(?:transparent|none|currentcolor)$/i.test(value)) return value;
    return value?'format non standard':'-';
  }
  function diagnosticImage(s) {
    if(!s || s==='none') return 'none';
    const kinds=[];
    const hasImage=/url\(|image-set\(|image\(|cross-fade\(/i.test(s);
    if(hasImage) kinds.push('image (URL masquee)');
    if(/gradient\(/i.test(s) && !hasImage) {
      const colors=(s.match(/(?:rgba?|hsla?|hwb|lab|lch|oklab|oklch|color)\([a-z0-9., /%+-]+\)/gi)||[]).slice(0,4).map(diagnosticColor);
      kinds.push('gradient '+colors.join(' / '));
    }
    return kinds.join(' + ')||'autre image';
  }
  function diagnosticLayer(e, pseudo) {
    const s=getComputedStyle(e,pseudo||null);
    if(pseudo && (s.content==='none'||s.content==='normal'||s.display==='none')) return '';
    const bg=diagnosticColor(s.backgroundColor), img=diagnosticImage(s.backgroundImage);
    const shadows=(s.boxShadow.match(/(?:rgba?|hsla?|color)\([a-z0-9., /%+-]+\)/gi)||[]).slice(0,2).map(diagnosticColor);
    if(pseudo && (bg==='rgba(0, 0, 0, 0)'||bg==='transparent') && img==='none' && !shadows.length) return '';
    const marker=e.getAttribute('data-nico-bg');
    const fgMarker=e.getAttribute('data-nico-fg');
    return (pseudo||'')+' bg '+bg+' | image '+img+
      ' | fg '+diagnosticColor(s.color)+' | fill '+diagnosticColor(s.webkitTextFillColor)+
      ' | op '+s.opacity+(shadows.length?' | ombre '+shadows.join(' / '):'')+
      (!pseudo?' | patch '+(Object.hasOwn(surfaces,marker)?marker:'-')+'/'+(Object.hasOwn(foregrounds,fgMarker)?fgMarker:'-')+
        ' | rayon '+Object.values(promoCorners).map(k=>s.getPropertyValue(k)).join('/')+
        ' | promo '+(e.getAttribute(promoBgMarker)||'-')+
        (img!=='none'?' | exclu promo '+(promoExcluded(e)?'OUI':'NON')+
          ' | bg taille '+s.backgroundSize+' | bg position '+s.backgroundPosition+
          ' | bg origine '+s.backgroundOrigin+' | bg clip '+s.backgroundClip+' | bg repetition '+s.backgroundRepeat:''):'');
  }
  function inspectable(e) {
    return e instanceof Element && e.isConnected && !protectedElement(e) &&
      !e.closest('[data-nico-diagnostic],[data-nico-top],input,textarea,select,[contenteditable=true]');
  }
  function inspectAt(x,y,target) {
    if(blocked() || !inspectable(target)) return ['Zone protegee ou indisponible'];
    const out=['V0.20 CSS | scope compte: '+(accountPage(location.hostname,location.pathname)?'OUI':'NON')+' | Shadow DOM ouverts: '+shadowRecords.size,
      'Theme actif: '+(themed?'OUI':'NON')+' | marqueur compte: '+(document.documentElement.hasAttribute('data-nico-account')?'OUI':'NON')];
    const seen=new Set();
    function add(e,label) {
      if(!inspectable(e)||seen.has(e)||seen.size>=9) return;
      seen.add(e);
      const r=e.getBoundingClientRect();
      const flags=[e.matches(control+',a,li')?'controle':'',e.matches(':active')?'active':'',e.matches(':hover')?'hover':'',e.matches(':focus')?'focus':'',e.matches('[aria-selected="true"],[aria-current="true"],[aria-pressed="true"]')?'selected':''].filter(Boolean).join(' ');
      out.push(label+' '+e.tagName+' '+Math.round(r.width)+'x'+Math.round(r.height)+(flags?' '+flags:'')+(e.shadowRoot?' [shadow ouvert]':'')+(e.getRootNode()?.host?' [interne]':''));
      out.push(diagnosticLayer(e,''));
      for(const pseudo of ['::before','::after']) {
        const layer=diagnosticLayer(e,pseudo);
        if(layer)out.push(layer);
      }
    }
    for(let n=target,depth=0;n && depth<8;n=composedParent(n),depth++) add(n,'N'+depth);
    for(const n of document.elementsFromPoint(x,y).slice(0,6))add(n,'Couche');
    for(const root of shadowRecords.keys()) {
      if(protectedElement(root.host))continue;
      const r=root.host.getBoundingClientRect();
      if(x>=r.left&&x<=r.right&&y>=r.top&&y<=r.bottom&&typeof root.elementsFromPoint==='function')
        for(const n of root.elementsFromPoint(x,y).slice(0,4))add(n,'Shadow');
    }
    return out;
  }
  function diagnostic() {
    if (!document.body || blocked() || document.querySelector('[data-nico-diagnostic]')) return;
    const host=document.createElement('div');
    host.setAttribute('data-nico-diagnostic','');
    host.style.cssText='all:initial!important;position:fixed!important;z-index:2147483647!important;bottom:74px!important;right:10px!important;max-width:96vw!important;';
    const shadow=host.attachShadow({mode:'open'});
    shadow.innerHTML='<style>button{background:#242424;color:#fff;border:1px solid #888;border-radius:10px;padding:8px;font:12px sans-serif}pre{box-sizing:border-box;white-space:pre-wrap;overflow-wrap:anywhere;max-height:58vh;overflow:auto;width:min(94vw,420px);background:#111;color:#fff;border:1px solid #888;border-radius:8px;padding:10px;font:12px/1.3 monospace;margin:4px 0}div{display:flex;gap:4px;justify-content:flex-end}button[hidden],pre[hidden]{display:none}</style><div><button id="open">AMOLED · Flash</button><button id="inspect" hidden>Inspecter CSS</button><button id="copy" hidden>Copier</button></div><pre hidden></pre>';
    const button=shadow.querySelector('#open'), inspect=shadow.querySelector('#inspect'), copy=shadow.querySelector('#copy'), panel=shadow.querySelector('pre');
    let selection=null, timer=0, fallback=0;
    function disarm() {
      if(selection)selection.abort();
      selection=null;clearTimeout(timer);clearTimeout(fallback);
      inspect.textContent='Inspecter CSS';
    }
    function showCounters() {
      const paints=performance.getEntriesByType('paint').map(x=>x.name+': '+Math.round(x.startTime)+'ms');
      panel.textContent=['V0.20 / injection '+began+'ms',...paints,
        'Scope compte: '+(accountPage(location.hostname,location.pathname)?'OUI':'NON')+' | Shadow DOM ouverts: '+shadowRecords.size,
        'Suspensions: '+stats.suspensions,'Formulaires caches: '+stats.hidden,'Champs visibles isoles: '+stats.isolated,
        'CSS retire/desactive: '+stats.styleLost,'Fond clair detecte: '+stats.white,
        'Recherche claire detectee: '+stats.searchWhite,
        'Derniers evenements:',...events].join('\n');
      panel.scrollTop=0;panel.hidden=false;inspect.hidden=false;copy.hidden=false;
    }
    button.addEventListener('click',()=>{
      disarm();
      if(!panel.hidden){panel.hidden=true;inspect.hidden=true;copy.hidden=true;return;}
      showCounters();
    });
    copy.addEventListener('click',async ()=>{
      try {
        if(blocked()||!host.isConnected)return;
        await navigator.clipboard.writeText(panel.textContent);
        copy.textContent='Copie';
      } catch(_) {copy.textContent='Capture ecran';}
      setTimeout(()=>{copy.textContent='Copier';},1700);
    });
    inspect.addEventListener('click',()=>{
      if(selection){disarm();showCounters();return;}
      panel.hidden=true;copy.hidden=true;
      inspect.textContent='Touchez le fond · Annuler';
      selection=new AbortController();
      const opts={capture:true,signal:selection.signal};
      let down=[],point=null;
      function eligible(event) {
        if(event.composedPath().includes(host))return false;
        if(!host.isConnected||blocked()){disarm();return false;}
        return true;
      }
      function finish() {
        if(!selection || !point) return;
        const now=inspectAt(point.x,point.y,point.e);
        const info=down.length && down.join('\n')!==now.join('\n')?
          ['AU TOUCHER',...down,'','APRES TOUCHER',...now]:now;
        disarm();panel.textContent=info.join('\n');panel.scrollTop=0;panel.hidden=false;copy.hidden=false;
      }
      window.addEventListener('pointerdown',event=>{
        if(!eligible(event))return;
        event.stopImmediatePropagation();
        point={x:event.clientX,y:event.clientY,e:event.composedPath()[0]||event.target};
        down=inspectAt(point.x,point.y,point.e);
      },opts);
      window.addEventListener('pointerup',event=>{
        if(!eligible(event))return;
        event.stopImmediatePropagation();
        if(point)fallback=setTimeout(finish,260);
      },opts);
      window.addEventListener('click',event=>{
        if(!eligible(event))return;
        event.preventDefault();event.stopImmediatePropagation();
        point={x:event.clientX,y:event.clientY,e:event.composedPath()[0]||event.target};
        finish();
      },opts);
      timer=setTimeout(()=>{disarm();if(host.isConnected)showCounters();},20000);
    });
    document.body.appendChild(host);
  }
  let wasWhite=false, wasSearchWhite=false;
  function guard() {
    if (document.hidden || !themed || blocked()) return;
    if (!style.isConnected || style.sheet?.disabled || style.textContent!==expectedCSS) {update();return;}
    const white=e=>{
      if(!e)return false;
      const c=rgba(getComputedStyle(e).backgroundColor);
      return c && c[3]>.65 && neutral(c.slice(0,3)) && luminance(c.slice(0,3))>.65;
    };
    const rootWhite=white(document.documentElement)||white(document.body);
    const search=Array.from(document.querySelectorAll('input[data-nico-search]')).find(e=>e.getBoundingClientRect().width>0 && !protectedElement(e));
    const searchWhite=!!search && white(search);
    if(rootWhite && !wasWhite){stats.white++;note('fond racine clair');}
    if(searchWhite && !wasSearchWhite){stats.searchWhite++;note('recherche claire');}
    wasWhite=!!rootWhite;wasSearchWhite=!!searchWhite;
    if(rootWhite||searchWhite) update();
  }
  update();
  diagnostic();
  document.addEventListener('scroll',rememberScroller,{capture:true,passive:true});
  window.addEventListener('scroll',rememberScroller,{passive:true});
  window.addEventListener('resize',scheduleTop,{passive:true});
  for(const name of ['focusin','focusout','click','visibilitychange'])
    document.addEventListener(name,scheduleTop,true);
  // Stylesheets may finish loading after the first DOM scan.
  document.addEventListener('load',event=>{
    if(event.target instanceof Element && event.target.matches('link[rel="stylesheet"]')) update();
    else photoLoaded(event);
  },true);
  let photoResize=0;
  window.addEventListener('resize',()=>{
    clearTimeout(photoResize);
    photoResize=setTimeout(()=>{
      if(!themed||blocked())return;
      document.querySelectorAll('img').forEach(roundPhoto);
      for(const root of shadowRecords.keys())root.querySelectorAll('img').forEach(roundPhoto);
    },180);
  });
  new MutationObserver(records=>{
    const changed=new Set();
    let rescan=false;
    const includeAncestors=e=>{
      for(let n=e,depth=0;n && depth<6;n=n.parentElement,depth++) {
        if(n===document.documentElement || n===document.body) break;
        changed.add(n);
      }
    };
    for (const r of records) {
      if (r.type==='characterData') {
        if(r.target.parentElement) {
          if (r.target.parentElement.matches('style') && r.target.parentElement!==style) rescan=true;
          includeAncestors(r.target.parentElement);
        }
      } else if (r.type==='attributes' && r.target instanceof Element) {
        if (r.target===document.documentElement || r.target===document.body) rescan=true;
        else {
          includeAncestors(r.target);
          r.target.querySelectorAll('*').forEach(e=>changed.add(e));
        }
      } else {
        if(r.target instanceof Element) {
          if(r.target.matches('style') && r.target!==style) rescan=true;
          else includeAncestors(r.target);
        }
        for (const node of r.addedNodes) {
          if (!(node instanceof Element)) {
            if(node.nodeType===3 && r.target instanceof Element) changed.add(r.target);
            continue;
          }
          if (node===style) continue;
          if (node.matches('style,link[rel="stylesheet"]')) rescan=true;
          changed.add(node);
          node.querySelectorAll('*').forEach(e=>changed.add(e));
        }
      }
    }
    // Never strip dark attributes on scroll/class changes. Apply new tiles
    // in the same mutation callback, before the next browser paint.
    if (rescan || !style.isConnected) update();
    else if (changed.size || blocked() || !themed) update(changed);
    diagnostic();
  }).observe(document,{childList:true,subtree:true,characterData:true,attributes:true,attributeFilter:['class','style','type','autocomplete','role','aria-modal','aria-selected','aria-pressed','aria-current','aria-expanded','aria-disabled','disabled','hidden']});
  // Pseudo-class styles can change on touch/focus without a DOM mutation.
  // Revisit only the touched account component and its surrounding rows.
  function refreshInteraction(event) {
    if (!accountPage(location.hostname,location.pathname) || blocked() || !(event.target instanceof Element) || protectedElement(event.target)) return;
    const touched=new Set();
    for(let n=event.composedPath()[0]||event.target, depth=0;n instanceof Element && n!==document.body && depth<6;n=composedParent(n),depth++) {
      if(n===document.documentElement) break;
      touched.add(n);
      if(n.matches('a,button,li,[role="button"],[role="menuitem"],[role="tab"]'))
        n.querySelectorAll('*').forEach(e=>touched.add(e));
    }
    requestAnimationFrame(()=>update(touched));
  }
  for(const name of ['pointerdown','pointerup','pointercancel','pointerover','focusin','focusout'])
    document.addEventListener(name,refreshInteraction,true);
  let path=location.href,lastShadowScan=0;
  // Restore the stylesheet on route changes or if a site renderer replaces it.
  setInterval(()=>{
    const reason=blockReason();
    if(location.href!==path || (!reason && (!style.isConnected || !themed)) || (reason && themed)) {
      if(location.href!==path){activeScroller=null;removeTopButton();}
      path=location.href;update();diagnostic();scheduleTop();
    }
    // A custom element can attach its shadow root on upgrade without
    // changing the light DOM. Discover those late roots at a low rate.
    if(!reason && themed && accountPage(location.hostname,location.pathname) && performance.now()-lastShadowScan>1200) {
      lastShadowScan=performance.now();
      const roots=discoverOpenRoots();
      if(roots.size!==shadowRecords.size||Array.from(roots).some(root=>!shadowRecords.has(root)))update();
    }
    guard();
  },160);
  window.addEventListener('pageshow',()=>{activeScroller=null;update();scheduleTop();});
})();
""".trimIndent()

private fun smaliString(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

@Suppress("unused")
val cdiscountAmoledPatch = patch(
    name = "Cdiscount AMOLED v0.20 (experimental)",
    description = "Use the existing WebView fallback and darken browsing pages. Early document-start theme for browsing, basket and customer account; excludes authentication and payment. Restores Android back navigation and improves customer account contrasts. Themes open customer-account Shadow DOM components; dark focus states for customer-account links; rounded product photos and promotional image backgrounds; floating scroll-to-top button; local CSS and native navigation diagnostics; guarded one-shot recovery from a failed Back navigation. v0.20.",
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
        val pageError = mutableClassDefBy("Lcdiscount/mobile/boottracking/BootTrackingWebViewClient;").methods.single {
            it.name == "onReceivedError" && it.returnType == "V" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/webkit/WebView;", "Landroid/webkit/WebResourceRequest;", "Landroid/webkit/WebResourceError;")
        }
        val httpError = mutableClassDefBy("Lcdiscount/mobile/boottracking/BootTrackingWebViewClient;").methods.single {
            it.name == "onReceivedHttpError" && it.returnType == "V" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/webkit/WebView;", "Landroid/webkit/WebResourceRequest;", "Landroid/webkit/WebResourceResponse;")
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
            invoke-static {p0, v$webViewRegister}, Lnico/amoled/DocumentStart;->installBackNavigation(Landroid/app/Activity;Landroid/webkit/WebView;)V
        """.trimIndent())
        fallback.returnEarly(true)
        pageError.addInstructions(0, """
            invoke-static {p1, p2, p3}, Lnico/amoled/DocumentStart;->traceError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V
        """.trimIndent())
        httpError.addInstructions(0, """
            invoke-static {p1, p2, p3}, Lnico/amoled/DocumentStart;->traceHttpError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceResponse;)V
        """.trimIndent())
        pageStarted.addInstructions(0, """
            if-eqz p1, :done
            const/4 t0, 0x0
            invoke-static {p1, p2, t0}, Lnico/amoled/DocumentStart;->tracePage(Landroid/webkit/WebView;Ljava/lang/String;Z)V
            const t0, -0x1000000
            invoke-virtual {p1, t0}, Landroid/webkit/WebView;->setBackgroundColor(I)V
            :done
            nop
        """.trimIndent())
        // The app already owns this WebViewClient. Preserve its original callbacks and routing.
        pageFinished.addInstructions(0, """
            if-eqz p1, :done
            const/4 t0, 0x1
            invoke-static {p1, p2, t0}, Lnico/amoled/DocumentStart;->tracePage(Landroid/webkit/WebView;Ljava/lang/String;Z)V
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
