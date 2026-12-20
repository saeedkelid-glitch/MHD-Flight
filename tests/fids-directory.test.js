const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict");
const code=fs.readFileSync("app/src/main/assets/fids-category.js","utf8");
const anchor=(href,name)=>({innerText:name,textContent:name,getAttribute:k=>k==="href"?href:null});
const select={name:"public_airport_id",id:"airport",getAttribute:()=>null,options:[{value:"102",textContent:"مشهد"},{value:"777",textContent:"فرودگاه آزمایشی"}]};
const ctx={URL,URLSearchParams,location:{protocol:"https:",hostname:"fids.airport.ir",pathname:"/",search:"",href:"https://fids.airport.ir/"},document:{querySelectorAll:q=>q==="a[href]"?[anchor("/888/test","فرودگاه نمونه"),anchor("https://example.com/999/test","غیر رسمی")]:q==="select"?[select]:[]}};
const r=vm.runInNewContext("("+code+")(0,'directory')",ctx);
assert.equal(r.airports.length,3);assert.equal(r.airports.some(a=>a.id==="999"),false);
ctx.location.pathname="/777/test";assert.equal(vm.runInNewContext("("+code+")(0,'read','102')",ctx).ok,false);
console.log("Official directory and airport isolation tests passed");
