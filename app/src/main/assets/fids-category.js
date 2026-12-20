(function(index,mode,airportId){
"use strict";
const labels=["پروازهای ورودی داخلی","پروازهای خروجی داخلی","پروازهای ورودی خارجی","پروازهای خروجی خارجی"];
if(location.protocol!=="https:"||location.hostname!=="fids.airport.ir")return {ok:false,reason:"نشانی FIDS تأیید نشد."};

function airportDirectory(){
 const result=new Map();
 function add(id,name){
  id=String(id||"");name=String(name||"").replace(/\s+/g," ").trim();
  if(!/^[1-9]\d{0,7}$/.test(id)||!name||name.length>100||!/[آ-یa-z]/i.test(name)||/انتخاب|جستجو|همه فرودگاه/.test(name))return;
  if(!result.has(id))result.set(id,{id,name});
 }
 function airportId(raw){
  try{const u=new URL(raw,location.href);if(u.origin!=="https://fids.airport.ir")return "";const p=u.pathname.match(/^\/([1-9]\d{0,7})(?:\/|$)/);return p?p[1]:u.searchParams.get("public_airport_id")||"";}catch{return "";}
 }
 for(const a of Array.from(document.querySelectorAll("a[href]")).slice(0,3000)){
  const id=airportId(a.getAttribute("href")),name=(a.innerText||a.textContent||a.getAttribute("title")||"").trim();
  if(id&&name&& !/پروازهای|ورودی|خروجی|صفحه اصلی/.test(name))add(id,name);
 }
 for(const s of Array.from(document.querySelectorAll("select")).slice(0,100)){
  const options=Array.from(s.options||[]),context=[s.name,s.id,s.getAttribute("aria-label"),s.getAttribute("title")].join(" ");
  const airport=/airport|فرودگاه/i.test(context)||options.some(o=>/فرودگاه|مهرآباد|مشهد/.test(o.textContent||""));
  if(!airport)continue;
  for(const o of options){const v=o.value||"";add(airportId(v)||v,o.textContent);}
 }
 return Array.from(result.values()).slice(0,200);
}
if(mode==="directory")return {ok:true,airports:airportDirectory()};
airportId=String(airportId||"102");
const pathId=location.pathname.match(/^\/([1-9]\d{0,7})(?:\/|$)/);
const queryId=new URLSearchParams(location.search).get("public_airport_id");
if(!/^[1-9]\d{0,7}$/.test(airportId)||!(pathId?pathId[1]===airportId:queryId===airportId))return {ok:false,reason:"فرودگاه انتخاب‌شده تأیید نشد."};
const norm=s=>String(s||"").replace(/[يى]/g,"ی").replace(/ك/g,"ک").replace(/[\s\u200c\u200e\u200f\u00a0]/g,"").trim();
const vis=e=>{for(let n=e;n&&n.nodeType===1;n=n.parentElement){const s=getComputedStyle(n);if(n.hidden||s.display==="none"||s.visibility==="hidden"||s.visibility==="collapse")return false;}return true;};
const primary=Array.from(document.querySelectorAll("a,button,[role=tab],[onclick],[data-toggle],[data-bs-toggle]")).slice(0,10000);
let fallback=null;
function find(i){
 const wanted=norm(labels[i]);
 let exact=primary.filter(e=>norm(e.textContent)===wanted&&vis(e));
 if(!exact.length){if(!fallback)fallback=Array.from(document.querySelectorAll("li,label,span,div")).slice(0,20000);exact=fallback.filter(e=>norm(e.textContent)===wanted&&vis(e));}
 const actions=exact.map(e=>{const a=e.closest("a,button,[role=tab],[onclick],[data-toggle],[data-bs-toggle]");return a&&norm(a.textContent)===wanted?a:e;});
 const unique=[...new Set(actions)];
 return unique.find(e=>e.matches("a,button,[role=tab],[onclick],[data-toggle],[data-bs-toggle]"))||unique.find(e=>!unique.some(other=>other!==e&&e.contains(other)))||null;
}
function target(e){
 if(!e)return null;
 for(const attr of ["aria-controls","data-bs-target","data-target","href"]){
  const v=e.getAttribute(attr);if(!v)continue;
  let id=attr==="aria-controls"?v:v.startsWith("#")?v.slice(1):"";
  if(!id&&attr==="href"){try{const u=new URL(v,location.href);if(u.origin===location.origin&&u.pathname===location.pathname)id=u.hash.slice(1);}catch{}}
  if(id){const p=document.getElementById(id);if(p&&p!==e)return p;}
 }
 return null;
}
function marked(e){
 if(!e)return false;
 const a=e.getAttribute("aria-selected"),c=e.getAttribute("aria-current");
 if(a==="true"||c==="true"||c==="page")return true;
 const own=e.classList;
 if(own&&["active","selected","current","is-active","ui-tabs-active"].some(x=>own.contains(x)))return true;
 const p=e.parentElement;
 return !!(p&&p.matches("li,[role=presentation]")&&["active","selected","current","ui-tabs-active"].some(x=>p.classList.contains(x)));
}
const controls=labels.map((_,i)=>find(i)), chosen=controls[index];
const targets=controls.map(target);
const p=targets[index];
const active=controls.map(marked);
const uniqueTarget=p&&targets.filter(x=>x===p).length===1;
const targetProven=uniqueTarget&&vis(p)&&targets.every((x,i)=>i===index||!x||!vis(x));
const activeProven=active[index]&&active.filter(Boolean).length===1;
const proof=targetProven||activeProven;

  const clean=s=>String(s||"").replace(/[\u061c\u200e\u200f\u202a-\u202e\u2066-\u2069\ufeff]/g,"").replace(/\s+/g," ").trim();
  const key=s=>clean(s).toLowerCase().replace(/[يى]/g,"ی").replace(/ك/g,"ک").replace(/[أإآ]/g,"ا").replace(/[\u0640\u064b-\u065f]/g,"").replace(/[\s\u200c\u200d:：↑↓↕▲▼△▽⇅↔⌃⌄]/g,"");
  const aliases={day:["روز","day"],registration:["رجیستر","رجیستری","registration"],aircraft:["هواپیما","نوع هواپیما","aircraft"],counter:["کانتر","counter"],belt:["نقاله","belt"],date:["تاریخ","date"],number:["شماره پرواز","شمارهٔ پرواز","شماره‌ی پرواز","کد پرواز","flight number","flight no","flight"],scheduled:["زمان برنامه ای","زمان برنامه‌ای","زمان برنامه","زمان برنامه ریزی شده","ساعت برنامه ای","ساعت برنامه","زمان مقرر","scheduled time","scheduled"],airline:["ایرلاین","شرکت هواپیمایی","نام ایرلاین","نام شرکت هواپیمایی","هواپیمایی","airline","carrier"],origin:["مبدا","مبدأ","شهر مبدا","فرودگاه مبدا","origin","from"],destination:["مقصد","شهر مقصد","فرودگاه مقصد","destination","to"],status:["وضعیت","وضعیت پرواز","flight status","status"],actual:["تاریخ و زمان واقعی","زمان واقعی","زمان انجام پرواز","ساعت واقعی","actual time","actual"],estimated:["زمان تخمینی","زمان پیش بینی شده","ساعت تخمینی","estimated time","estimated"]};
  const field=s=>Object.keys(aliases).find(k=>aliases[k].some(a=>key(a)===key(s)));
  const attr=(e,k)=>e?.getAttribute?.(k)||"";
  const list=(e,q)=>Array.from(e?.querySelectorAll?.(q)||[]);
  const cells=r=>Array.from(r?.cells||[]);
  const bodyRows=t=>Array.from(t.tBodies||[]).flatMap(b=>Array.from(b.rows||[]));
  function visible(e){
    for(let n=e;n&&n.nodeType===1;n=n.parentElement){const s=getComputedStyle(n);if(n.hidden||s.display==="none"||s.visibility==="hidden"||s.visibility==="collapse")return false;}
    return true;
  }
  function uniqueField(candidates){
    const hits=[...new Set(candidates.map(field).filter(Boolean))];
    return hits.length===1?hits[0]:undefined;
  }
  function header(c){
    const candidates=[c.innerText,c.textContent,attr(c,"title"),attr(c,"aria-label"),attr(c,"abbr"),attr(c,"data-title"),attr(c,"data-label")];
    for(const n of list(c,"a,button,span,label,strong,abbr,div"))candidates.push(n.innerText,n.textContent,attr(n,"title"),attr(n,"aria-label"));
    return uniqueField(candidates);
  }
  function cellLabel(c){
    const candidates=["data-label","data-title","data-th","data-header","data-column","aria-label"].map(k=>attr(c,k));
    for(const id of attr(c,"headers").split(/\s+/).filter(Boolean)){const h=document.getElementById?.(id);if(h)candidates.push(h.innerText,h.textContent);}
    for(const n of list(c,"label,[data-label],[data-title],.label,.cell-label,.table-label"))candidates.push(n.innerText,n.textContent,attr(n,"data-label"),attr(n,"data-title"));
    const raw=String(c.innerText||c.textContent||"").trim();
    if(raw.includes("\n"))candidates.push(raw.split(/\n/)[0]);
    const colon=raw.match(/^([^:：]{1,60})[:：]/);if(colon)candidates.push(colon[1]);
    return uniqueField(candidates);
  }
  function value(c,k){
    const raw=String(c.innerText||c.textContent||"");
    const parts=raw.split(/\n+/).map(clean).filter(Boolean);
    while(parts.length>1&&field(parts[0])===k)parts.shift();
    let v=clean(parts.join(" "));
    const colon=v.match(/^([^:：]{1,60})[:：]\s*(.*)$/);
    if(colon&&field(colon[1])===k)v=colon[2];
    if(field(v)===k)v="";
    if(!v){const im=c.querySelector?.("img[alt],img[title]");if(im)v=clean(attr(im,"alt")||attr(im,"title"));}
    if(!v&&k==="airline")v=clean(attr(c,"title"));
    return v.slice(0,240);
  }
  const span=c=>Math.max(1,Number(c.colSpan)||1);
  function expand(cs,mapper){return cs.flatMap(c=>{const n=span(c);return n===1?[mapper(c)]:Array(Math.min(n,100)).fill(undefined);});}
  const required=["number","scheduled","airline","status"];
  function direction(h){
    if(!required.every(k=>h.filter(x=>x===k).length===1))return null;
    const o=h.filter(x=>x==="origin").length,d=h.filter(x=>x==="destination").length;
    return o===1&&d===0?"ورودی":d===1&&o===0?"خروجی":null;
  }
  function maps(t){
    const heads=Array.from(t.tHead?.rows||[]);
    // Some responsive tables place a TH header row in the body instead of THEAD.
    for(const r of bodyRows(t).slice(0,8))if(cells(r).some(c=>c.tagName==="TH"))heads.push(r);
    const candidates=heads.map(r=>expand(cells(r),header)).filter(h=>direction(h));
    const unique=[...new Map(candidates.map(h=>[JSON.stringify(h),h])).values()];
    return unique;
  }
  const logoCache=new Map();
  function airlineLogo(c){
    // Use only images supplied by FIDS inside the airline cell.
    const images=list(c,"img");
    if(images.length!==1)return "";
    const im=images[0],src=im.currentSrc||im.src||"";
    if(!src||!im.complete||!im.naturalWidth||!im.naturalHeight)return "";
    if(logoCache.has(src))return logoCache.get(src);
    let result="";
    try{
      const u=new URL(src,location.href);
      if(u.protocol!=="https:"||u.hostname!=="fids.airport.ir")return "";
      const canvas=document.createElement("canvas"),ratio=Math.min(1,96/Math.max(im.naturalWidth,im.naturalHeight));
      canvas.width=Math.max(1,Math.round(im.naturalWidth*ratio));canvas.height=Math.max(1,Math.round(im.naturalHeight*ratio));
      canvas.getContext("2d").drawImage(im,0,0,canvas.width,canvas.height);
      const data=canvas.toDataURL("image/png");if(data.length<=40000&&data.startsWith("data:image/png;base64,"))result=data.slice(22);
    }catch{}
    logoCache.set(src,result);return result;
  }
  function extractRow(r,h){
    const cs=cells(r);if(!cs.length||cs.some(c=>Number(c.rowSpan)>1))return null;
    const expanded=cs.flatMap(c=>span(c)===1?[c]:Array(Math.min(span(c),100)).fill(null));
    // Observed FIDS layout: the first two header columns (day and scheduled)
    // are represented by a single TD, e.g. "یکشنبه 08:00".
    // Only collapse this explicitly identified pair, never shift arbitrary columns.
    let mergedDay=false;
    if(expanded.length===h.length-1&&h[0]==="day"&&h[1]==="scheduled"){
      const raw=value(expanded[0],"scheduled");
      if(!/^(?:شنبه|یکشنبه|دوشنبه|سه[\s\u200c]*شنبه|چهارشنبه|پنج[\s\u200c]*شنبه|جمعه)\s*[0-9۰-۹٠-٩]{1,2}:[0-9۰-۹٠-٩]{2}(?:\s|$)/.test(raw))return null;
      h=h.slice(1);mergedDay=true;
    }
    if(expanded.length!==h.length)return null;
    const row={};
    for(let i=0;i<h.length;i++){const k=h[i],c=expanded[i];if(!k||!c)continue;
      const label=cellLabel(c);if(label&&label!==k)return null;
      row[k]=value(c,k);
      if(k==="airline"){const logo=airlineLogo(c);if(logo)row.logo=logo;}
    }
    const number=clean(row.number),city=clean(row.origin||row.destination);
    if(!number||number.length>40||!/[0-9۰-۹٠-٩]/.test(number)||!city||!row.scheduled)return null;
    if(mergedDay&&!/^[A-Z0-9۰-۹٠-٩\u0600-\u06ff -]{2,24}$/i.test(number))return null;
    if(field(number)||field(city))return null;
    return row;
  }
  function tableRead(t){
    const hs=maps(t),rows=[],dirs=new Set();let matched=hs.length>0;
    for(const r of bodyRows(t)){
      if(rows.length>=1500||!visible(r))continue;
      const cs=cells(r);
      if(cs.some(c=>c.tagName==="TH"))continue;
      const own=expand(cs,cellLabel),ownDir=direction(own);
      // Prefer explicit per-cell labels; otherwise use a uniquely compatible header.
      const options=ownDir?[own]:hs;
      if(ownDir)matched=true;
      const possible=options.map(h=>({dir:direction(h),row:extractRow(r,h)})).filter(x=>x.row);
      const unique=[...new Map(possible.map(x=>[JSON.stringify(x),x])).values()];
      if(unique.length!==1)continue;
      dirs.add(unique[0].dir);rows.push(unique[0].row);
    }
    return {matched,rows,direction:dirs.size===1?[...dirs][0]:null};
  }
  function inspect(t){
    const short=s=>clean(s).slice(0,100);
    const describe=c=>({text:short(c.textContent),visibleText:short(c.innerText),tag:c.tagName||"",span:span(c),field:header(c)||cellLabel(c)||"",labels:Object.fromEntries(["data-label","data-title","data-th","data-header","aria-label","title","headers"].map(k=>[k,short(attr(c,k))]).filter(x=>x[1])),children:list(c,"a,button,span,label").slice(0,4).map(n=>short(n.textContent))});
    const rows=bodyRows(t);
    return {id:t.id||"",visible:visible(t),rows:rows.length,headers:Array.from(t.tHead?.rows||[]).slice(0,4).map(r=>cells(r).slice(0,20).map(describe)),sample:visible(t)?rows.slice(0,2).map(r=>cells(r).slice(0,20).map(describe)):[],maps:maps(t),parsed:visible(t)?tableRead(t).rows.length:null};
  }
  function readTables(scope){
    const groups=[],seen=new Set();let matched=0;
    for(const t of Array.from(scope.querySelectorAll("table")).slice(0,100)){
      if(!visible(t))continue;
      const r=tableRead(t);if(r.matched)matched++;
      if(!r.rows.length||!r.direction)continue;
      const signature=JSON.stringify([r.direction,r.rows]);if(seen.has(signature))continue;
      seen.add(signature);groups.push({direction:r.direction,rows:r.rows});
    }
    if(!groups.length)return {ok:false,matched,reason:matched?"ردیف قابل خواندن پیدا نشد؛ این به معنی نبود پرواز نیست.":"ساختار ستون‌های جدول فعال هنوز شناسایی نشد."};
    return {ok:true,groups,matched};
  }
if(mode==="diagnostic")return {ok:true,labels:controls.map((e,i)=>({label:labels[i],found:!!e,tag:e?.tagName||"",active:active[i],target:targets[i]?.id||"",targetVisible:!!targets[i]&&vis(targets[i])})),tables:Array.from(document.querySelectorAll("table")).slice(0,8).map(inspect),ready:document.readyState};
if(!chosen)return {ok:false,reason:"کنترل دسته پرواز در FIDS پیدا نشد."};
if(mode==="select"){
 if(!proof){
  if(chosen.matches("a")){const h=chosen.getAttribute("href");if(h&&!h.startsWith("#")&&!h.startsWith("javascript:")){try{const u=new URL(h,location.href);if(u.origin!==location.origin||!(u.pathname.startsWith("/"+airportId+"/")||u.pathname==="/"+airportId||u.searchParams.get("public_airport_id")===airportId))return {ok:false,reason:"مسیر دسته خارج از تابلوی مشهد است."};}catch{return {ok:false,reason:"نشانی دسته معتبر نیست."};}}}
  chosen.click();
 }
 return {ok:true};
}
if(!proof)return {ok:false,reason:"فعال بودن دسته انتخاب‌شده هنوز تأیید نشده است."};
const scope=uniqueTarget&&vis(p)?(p.matches("table")?{querySelectorAll:()=>[p]}:p):document;
const result=readTables(scope);
if(!result.ok)return result;
const expectedDirection=index%2===0?"ورودی":"خروجی";
if(result.groups.length!==1||result.groups[0].direction!==expectedDirection)return {ok:false,reason:"جدول این دسته به‌طور یکتا تأیید نشد."};
return {ok:true,category:index,airportId,airports:airportDirectory(),rows:result.groups[0].rows};
})