const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict");
const code=fs.readFileSync("app/src/main/assets/fids-category.js","utf8");
const reader=fs.readFileSync("app/src/main/assets/fids-reader.js","utf8");
const labels=["پروازهای ورودی داخلی","پروازهای خروجی داخلی","پروازهای ورودی خارجی","پروازهای خروجی خارجی"];
const makeCell=(s,tag="TD",children=[])=>({tagName:tag,textContent:s,innerText:s,colSpan:1,rowSpan:1,querySelector:()=>null,querySelectorAll:()=>children,getAttribute:()=>null});
function fixture(){
 let selected=1;
 const tables=labels.map((_,i)=>{
   const arrival=i%2===0;
   const h=["روز","زمان برنامه ای","ایرلاین","شماره پرواز",arrival?"مبدا":"مقصد","وضعیت",...(i===3?[]:[arrival?"نقاله":"کانتر"]),arrival?"زمان واقعی":"تاریخ و زمان واقعی","رجیستر","هواپیما","تاریخ"];
   // Actual report from the phone: duplicated TH text with a single A child.
   const heads=h.map(s=>makeCell(s+s,"TH",[makeCell(s,"A")]));
   // The two departure rows are from the supplied device report. Other categories
   // use the reported header structure with synthetic row values.
   const values=i===1?[
     ["یکشنبه 08:00","پويا","PYA2376","بیرجند","پروازکرد09:18","2","09:18","EPPUN","EMB","2026-12-20"],
     ["یکشنبه 08:35","نسیم ایر","NSN4601","تهران","پروازکرد12:58","1-2","12:58","","","2026-12-20"]
   ]:[["یکشنبه 08:00","پويا","PYA2376","بیرجند","طبق برنامه",...(i===3?[]:["2"]),"09:18","EPPUN","EMB","2026-12-20"]];
   const t={nodeType:1,id:"",tHead:{rows:[{cells:heads}]},tBodies:[{rows:values.map(v=>({nodeType:1,cells:v.map(s=>makeCell(s))}))}]};
   for(const r of t.tBodies[0].rows)r.parentElement=t;
   return t;
 });
 const controls=labels.map((s,i)=>({nodeType:1,tagName:"BUTTON",textContent:s,closest(){return this},matches(q){return q!=="a"},contains(e){return e===this},getAttribute(k){return k==="aria-selected"?String(selected===i):null},classList:{contains:()=>false},click(){selected=i}}));
 const ctx={location:{protocol:"https:",hostname:"fids.airport.ir",pathname:"/102/test",search:"",href:"https://fids.airport.ir/102/test"},URL,URLSearchParams,document:{readyState:"complete",querySelectorAll:q=>q==="table"?tables:controls,getElementById:()=>null},getComputedStyle:e=>({display:tables.includes(e)&&tables.indexOf(e)!==selected?"none":"block",visibility:"visible"})};
 return {tables,ctx,run:(i,m)=>vm.runInNewContext("("+code+")("+i+","+JSON.stringify(m)+")",ctx)};
}
const f=fixture(),r=f.run(1,"read");assert.equal(r.ok,true,JSON.stringify(r));assert.equal(r.rows.length,2);
assert.equal(r.rows[0].number,"PYA2376");assert.equal(r.rows[0].airline,"پويا");assert.equal(r.rows[0].destination,"بیرجند");assert.equal(r.rows[0].scheduled,"یکشنبه 08:00");assert.equal(r.rows[0].actual,"09:18");assert.equal(r.rows[0].registration,"EPPUN");assert.equal(r.rows[0].aircraft,"EMB");assert.equal(r.rows[0].counter,"2");assert.equal(r.rows[0].date,"2026-12-20");
assert.equal(r.rows[1].number,"NSN4601");assert.equal(r.rows[1].actual,"12:58");assert.equal(r.rows[1].registration,"");
assert.equal(vm.runInNewContext(reader,f.ctx).groups[0].rows.length,2);
for(let i=0;i<4;i++){assert.equal(f.run(i,"select").ok,true);const a=f.run(i,"read");assert.equal(a.ok,true,JSON.stringify(a));assert.equal(a.rows[0][i%2?"destination":"origin"],"بیرجند");}
assert.equal(f.run(0,"read").ok,false);
const bad=fixture();bad.tables[1].tBodies[0].rows.forEach(r=>r.cells.shift());assert.equal(bad.run(1,"read").ok,false);
const wrong=fixture();wrong.tables[1].tBodies[0].rows.forEach(r=>{r.cells[0]=makeCell("نامعتبر")});assert.equal(wrong.run(1,"read").ok,false);
console.log("Device-report regression passed: both reported departures and all four header layouts");
