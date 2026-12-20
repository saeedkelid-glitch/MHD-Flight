const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict");
const code=fs.readFileSync("app/src/main/assets/fids-category.js","utf8");
const labels=["پروازهای ورودی داخلی","پروازهای خروجی داخلی","پروازهای ورودی خارجی","پروازهای خروجی خارجی"];
function fixture(){
 let selected=0;
 const cells=xs=>xs.map(s=>({textContent:s,innerText:s,colSpan:1,rowSpan:1,querySelector:()=>null}));
 const panels=labels.map((_,i)=>{
  const p={nodeType:1,id:"panel"+i,matches:()=>false};
  const t={nodeType:1,parentElement:p,tHead:{rows:[{cells:cells(["زمان برنامه ای","ایرلاین","شماره پرواز",i%2?"مقصد":"مبدا","وضعیت"])}]},tBodies:[{rows:[{nodeType:1,cells:cells(["۲۱:۰۰","تابان","HH"+(100+i),"شهر "+i,"طبق برنامه"])}]}]};
  t.tBodies[0].rows[0].parentElement=t;p.querySelectorAll=()=>[t];return p;
 });
 const controls=labels.map((s,i)=>({nodeType:1,tagName:"A",textContent:s,closest(){return this},matches(){return true},contains(e){return e===this},getAttribute(k){return k==="href"?"#panel"+i:k==="aria-selected"?String(selected===i):null},classList:{contains:()=>false},click(){selected=i}}));
 const ctx={location:{protocol:"https:",hostname:"fids.airport.ir",pathname:"/102/test",search:"",href:"https://fids.airport.ir/102/test"},URL,URLSearchParams,document:{readyState:"complete",querySelectorAll:q=>q==="table"?panels.flatMap(p=>p.querySelectorAll()):controls,getElementById:id=>panels.find(p=>p.id===id)},getComputedStyle:e=>({display:panels.includes(e)&&panels.indexOf(e)!==selected?"none":"block",visibility:"visible"})};
 return {ctx,controls,panels,run:(i,m)=>vm.runInNewContext("("+code+")("+i+","+JSON.stringify(m)+")",ctx)};
}
const f=fixture();
assert.equal(f.run(1,"read").ok,false);
for(let i=0;i<4;i++){assert.equal(f.run(i,"select").ok,true);let r=f.run(i,"read");assert.equal(r.ok,true);assert.equal(r.category,i);assert.equal(r.rows[0].number,"HH"+(100+i));}
assert.equal(f.run(0,"read").ok,false);
assert.equal(f.run(3,"diagnostic").labels.length,4);
f.ctx.location.hostname="example.com";assert.equal(f.run(3,"read").ok,false);
console.log("Synthetic category selection and extraction tests passed");