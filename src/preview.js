// 미리보기 전용: 저장소 대신 예시 내역을 메모리에 둔다
{const D=new Map,L=new Set,meta={fromCache:false,hasPendingWrites:false};let n=0;
const fire=()=>L.forEach(f=>f());
const on=(g,f)=>{const h=()=>f(g());L.add(h);setTimeout(h);return()=>L.delete(h)};
const doc=p=>({id:p.split('/')[1],async set(d){D.set(p,structuredClone(d));fire()},async delete(){D.delete(p);fire()},onSnapshot:f=>on(()=>({exists:D.has(p),data:()=>D.get(p),metadata:meta}),f)});
const db={doc,collection:c=>({doc:i=>doc(c+'/'+(i||'n'+ ++n)),onSnapshot:f=>on(()=>({docs:[...D].filter(([k])=>k.startsWith(c+'/')).map(([k,v])=>({id:k.split('/')[1],data:()=>v})),metadata:meta}),f)})};
const t=new Date(),day=b=>{const d=new Date(t.getFullYear(),t.getMonth(),t.getDate()-b);return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0')};
D.set('members/a',{name:'나',at:1});D.set('members/b',{name:'배우자',at:2});D.set('settings/main',{name:'',budget:1500000});
[[0,'out','joint',45000,'약속','나들이 점심과 카페','a'],[0,'out','own',12000,'카페·간식','','b'],[0,'out','joint',68400,'장보기','주말 장보기','b'],[0,'in','',3000000,'월급','','a'],[1,'out','own',23000,'여가·여행','영화','a'],[2,'out','joint',180000,'주거·관리비','관리비','a']]
 .forEach(([b,type,kind,amount,cat,memo,by],i)=>D.set('entries/s'+i,{type,...(kind?{kind}:{}),amount,cat,memo,by,date:day(b),at:100-i}));
window.DEMO={use:async k=>k==='db'?db:null};window.CODE='미리보기에는 초대 코드가 없어요';window.BOOT=Promise.resolve();}
