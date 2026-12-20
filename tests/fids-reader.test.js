const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const script=fs.readFileSync('app/src/main/assets/fids-reader.js','utf8');
const cell=s=>({textContent:s,innerText:s,colSpan:1,rowSpan:1,querySelector:()=>null});
const row=values=>({nodeType:1,cells:values.map(cell)});
function table(dir,hidden=false,values=['یکشنبه ۲۱:۰۰','وارش','VRH۵۸۴۰','تهران','طبق برنامه']){
 const t={nodeType:1,hidden,tHead:{rows:[row(['زمان برنامه ای','ایرلاین','شماره پرواز',dir,'وضعیت'])]},tBodies:[{rows:[row(values)]}]};
 t.tBodies[0].rows[0].parentElement=t;return t;
}
function run(tables,host='fids.airport.ir'){
 return vm.runInNewContext(script,{location:{protocol:'https:',hostname:host,pathname:'/102/test',search:''},URLSearchParams,document:{querySelectorAll:()=>tables},getComputedStyle:()=>({display:'table',visibility:'visible'})});
}
let a=run([table('مبدا'),table('مقصد',true),table('مبدا')]);assert.equal(a.ok,true);assert.equal(a.groups.length,1);assert.equal(a.groups[0].direction,'ورودی');assert.equal(a.groups[0].rows[0].number,'VRH۵۸۴۰');assert.equal(a.groups[0].rows[0].origin,'تهران');
a=run([table('مقصد',false,['۲۱:۰۰','تابان','HH۱۲۳','کیش','طبق برنامه'])]);assert.equal(a.groups[0].direction,'خروجی');assert.equal(a.groups[0].rows[0].destination,'کیش');
assert.equal(run([table('مبدا',true)]).ok,false);
assert.equal(run([table('مبدا')],'example.com').ok,false);
assert.equal(run([table('مبدا',false,['','','بدون پرواز','',''])]).ok,false);
console.log('Synthetic FIDS table reader tests passed');