(()=>{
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
  for(const t of Array.from(document.querySelectorAll("table")).slice(0,100)){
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
})()