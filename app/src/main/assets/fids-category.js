(function(index,mode){
"use strict";
const labels=["پروازهای ورودی داخلی","پروازهای خروجی داخلی","پروازهای ورودی خارجی","پروازهای خروجی خارجی"];
if(location.protocol!=="https:"||location.hostname!=="fids.airport.ir"||!(location.pathname.startsWith("/102/")||location.pathname==="/102"||new URLSearchParams(location.search).get("public_airport_id")==="102"))return {ok:false,reason:"نشانی مشهد تأیید نشد."};
const norm=s=>String(s||"").replace(/[يى]/g,"ی").replace(/ك/g,"ک").replace(/[\s\u200c\u200e\u200f\u00a0]/g,"").trim();
const vis=e=>{for(let n=e;n&&n.nodeType===1;n=n.parentElement){const s=getComputedStyle(n);if(n.hidden||s.display==="none"||s.visibility==="hidden"||s.visibility==="collapse")return false;}return true;};
const all=Array.from(document.querySelectorAll("a,button,[role=tab],li,label,span,div")).slice(0,20000);
function find(i){
 const wanted=norm(labels[i]);
 const exact=all.filter(e=>vis(e)&&norm(e.textContent)===wanted);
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
if(mode==="diagnostic")return {ok:true,labels:controls.map((e,i)=>({label:labels[i],found:!!e,tag:e?.tagName||"",active:active[i],target:targets[i]?.id||"",targetVisible:!!targets[i]&&vis(targets[i])})),tables:Array.from(document.querySelectorAll("table")).slice(0,30).map(t=>({id:t.id,visible:vis(t),rows:t.tBodies?.[0]?.rows.length||0})),ready:document.readyState};
if(!chosen)return {ok:false,reason:"کنترل دسته پرواز در FIDS پیدا نشد."};
if(mode==="select"){
 if(!proof){
  if(chosen.matches("a")){const h=chosen.getAttribute("href");if(h&&!h.startsWith("#")&&!h.startsWith("javascript:")){try{const u=new URL(h,location.href);if(u.origin!==location.origin||!(u.pathname.startsWith("/102/")||u.pathname==="/102"||u.searchParams.get("public_airport_id")==="102"))return {ok:false,reason:"مسیر دسته خارج از تابلوی مشهد است."};}catch{return {ok:false,reason:"نشانی دسته معتبر نیست."};}}}
  chosen.click();
 }
 return {ok:true};
}
if(!proof)return {ok:false,reason:"فعال بودن دسته انتخاب‌شده هنوز تأیید نشده است."};
const scope=uniqueTarget&&vis(p)?(p.matches("table")?{querySelectorAll:()=>[p]}:p):document;
const result=(()=>{
  "use strict";
  if(location.protocol!=="https:"||location.hostname!=="fids.airport.ir"||
     !(location.pathname.startsWith("/102/")||location.pathname==="/102"||
       new URLSearchParams(location.search).get("public_airport_id")==="102"))
    return {ok:false,reason:"صفحه رسمی مشهد باز نیست."};
  const clean=s=>String(s||"").replace(/\u00a0/g," ").replace(/\s+/g," ").trim();
  const key=s=>clean(s).replace(/[يى]/g,"ی").replace(/ك/g,"ک").replace(/[أإآ]/g,"ا").replace(/[\s\u200c\u200f\u200e:：]/g,"");
  const aliases={number:["شماره پرواز"],scheduled:["زمان برنامه ای","زمان برنامه‌ای","زمان برنامه"],airline:["ایرلاین","شرکت هواپیمایی"],origin:["مبدا","مبدأ"],destination:["مقصد"],status:["وضعیت","وضعیت پرواز"],actual:["زمان واقعی","زمان انجام پرواز"],estimated:["زمان تخمینی","زمان پیش بینی شده"]};
  const field=s=>Object.keys(aliases).find(k=>aliases[k].some(a=>key(a)===key(s)));
  function visible(e){
    for(let n=e;n&&n.nodeType===1;n=n.parentElement){
      const s=getComputedStyle(n);
      if(n.hidden||s.display==="none"||s.visibility==="hidden"||s.visibility==="collapse")return false;
    }
    return true;
  }
  function value(c,header){
    const raw=String(c.innerText||c.textContent||"");
    const parts=raw.split(/\n+/).map(clean).filter(Boolean);
    if(parts.length>1&&field(parts[0])===header)parts.shift();
    let v=clean(parts.join(" "));
    if(!v){const im=c.querySelector("img[alt]");if(im)v=clean(im.getAttribute("alt"));}
    return v.slice(0,240);
  }
  const groups=[],seen=new Set();let matched=0;
  for(const t of Array.from(scope.querySelectorAll("table")).slice(0,100)){
    if(!visible(t)||!t.tHead)continue;
    const heads=Array.from(t.tHead.rows).map(r=>Array.from(r.cells).map(c=>field(c.textContent)));
    const h=heads.find(a=>["number","scheduled","airline","status"].every(k=>a.includes(k))&&(a.includes("origin")||a.includes("destination")));
    if(!h||h.includes("origin")&&h.includes("destination"))continue;
    matched++;
    const direction=h.includes("origin")?"ورودی":"خروجی";
    const rows=[];
    for(const body of Array.from(t.tBodies)){
      for(const r of Array.from(body.rows)){
        if(rows.length>=1500||!visible(r))continue;
        const cells=Array.from(r.cells);
        if(cells.length!==h.length||cells.some(c=>c.colSpan>1||c.rowSpan>1))continue;
        const row={};
        h.forEach((k,i)=>{if(k)row[k]=value(cells[i],k)});
        if(!row.number||row.number.length>40||!/[0-9۰-۹٠-٩]/.test(row.number)||!(row.origin||row.destination))continue;
        rows.push(row);
      }
    }
    if(!rows.length)continue;
    // Ignore only identical responsive copies of entire tables, not repeated flights.
    const signature=JSON.stringify([direction,rows]);
    if(seen.has(signature))continue;
    seen.add(signature);groups.push({direction,rows});
  }
  if(!groups.length)return {ok:false,matched,reason:matched?"ردیف قابل خواندن پیدا نشد؛ این به معنی نبود پرواز نیست.":"ساختار جدول فعال هنوز شناسایی نشد."};
  return {ok:true,groups,matched};
})();
if(!result.ok)return result;
const direction=index%2===0?"ورودی":"خروجی";
if(result.groups.length!==1||result.groups[0].direction!==direction)return {ok:false,reason:"جدول این دسته به‌طور یکتا تأیید نشد."};
return {ok:true,category:index,rows:result.groups[0].rows};
})