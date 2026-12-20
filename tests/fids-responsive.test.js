
const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict");
const code=fs.readFileSync("app/src/main/assets/fids-category.js","utf8");
const labels=["پروازهای ورودی داخلی","پروازهای خروجی داخلی","پروازهای ورودی خارجی","پروازهای خروجی خارجی"];
function fixture(mode){
 let selected=0;
 const cell=(s,tag="TD",attrs={},children=[])=>({tagName:tag,textContent:s,innerText:s,colSpan:1,rowSpan:1,getAttribute:k=>attrs[k]||null,querySelector:()=>null,querySelectorAll:()=>children});
 const tables=labels.map((_,i)=>{
   const h=["زمان برنامه ای","ایرلاین","شماره پرواز",i%2?"مقصد":"مبدا","وضعیت"];
   const v=["۲۱:۰۰","وارش","VRH"+(100+i),"تهران","طبق برنامه"];
   const heads=h.map(s=>cell(s+" مرتب‌سازی","TH",{},[cell(s,"A")]));
   const data=v.map((s,j)=>cell(mode==="labels"?h[j]+"\n"+s:s,"TD",mode==="labels"?{"data-title":h[j]}:{}));
   const t={nodeType:1,id:"",tHead:mode==="labels"?null:{rows:[{cells:heads}]},tBodies:[{rows:[{nodeType:1,cells:data}]}]};
   t.tBodies[0].rows[0].parentElement=t;
   if(mode==="ambiguous")t.tHead.rows.push({cells:[heads[2],heads[1],heads[0],heads[3],heads[4]]});
   if(mode==="wrongDirection")t.tHead.rows[0].cells[3]=cell(i%2?"مبدا":"مقصد","TH");
   return t;
 });
 const controls=labels.map((s,i)=>({nodeType:1,tagName:"BUTTON",textContent:s,closest(){return this},matches(q){return q!=="a"},contains(e){return e===this},getAttribute(k){return k==="aria-selected"?String(selected===i):null},classList:{contains:()=>false},click(){selected=i}}));
 const ctx={location:{protocol:"https:",hostname:"fids.airport.ir",pathname:"/102/test",search:"",href:"https://fids.airport.ir/102/test"},URL,URLSearchParams,document:{readyState:"complete",querySelectorAll:q=>q==="table"?tables:controls,getElementById:()=>null},getComputedStyle:e=>({display:tables.includes(e)&&tables.indexOf(e)!==selected?"none":"block",visibility:"visible"})};
 return {run:(i,m)=>vm.runInNewContext("("+code+")("+i+","+JSON.stringify(m)+")",ctx)};
}
for(const mode of ["nested","labels"]){
 const f=fixture(mode);
 for(let i=0;i<4;i++){assert.equal(f.run(i,"select").ok,true);const r=f.run(i,"read");assert.equal(r.ok,true,JSON.stringify(r));assert.equal(r.rows[0].number,"VRH"+(100+i));assert.equal(r.rows[0].scheduled,"۲۱:۰۰");}
 assert.equal(f.run(0,"read").ok,false);
 const d=f.run(3,"diagnostic");assert.equal(d.tables.filter(t=>t.visible).length,1);assert.equal(d.tables[3].sample[0].length,5);
}
assert.equal(fixture("ambiguous").run(0,"read").ok,false);
assert.equal(fixture("wrongDirection").run(0,"read").ok,false);
console.log("Responsive headers, labeled cells, category proof and diagnostic tests passed");
