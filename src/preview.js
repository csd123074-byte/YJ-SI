// 미리보기 전용: 저장소 대신 예시 내역을 메모리에 둔다
{const D=new Map,L=new Set,meta={fromCache:false,hasPendingWrites:false};let n=0;
const fire=()=>L.forEach(f=>f());
const on=(g,f)=>{const h=()=>f(g());L.add(h);setTimeout(h);return()=>L.delete(h)};
const doc=p=>({id:p.split('/')[1],async set(d){D.set(p,structuredClone(d));fire()},async delete(){D.delete(p);fire()},onSnapshot:f=>on(()=>({exists:D.has(p),data:()=>D.get(p),metadata:meta}),f)});
const db={doc,collection:c=>({doc:i=>doc(c+'/'+(i||'n'+ ++n)),onSnapshot:f=>on(()=>({docs:[...D].filter(([k])=>k.startsWith(c+'/')).map(([k,v])=>({id:k.split('/')[1],data:()=>v})),metadata:meta}),f)})};
const t=new Date(),day=d=>t.getFullYear()+'-'+String(t.getMonth()+1).padStart(2,'0')+'-'+String(d||t.getDate()).padStart(2,'0');
D.set('members/a',{name:'나',at:1});D.set('members/b',{name:'배우자',at:2});D.set('settings/main',{name:'',budget:1500000});
[[0,'out','joint',45000,'약속','나들이 점심과 카페','a'],[0,'out','own',12000,'카페·간식','','b'],[9,'out','joint',68400,'장보기','주말 장보기','b'],[25,'in','',3000000,'월급','','a'],[14,'out','own',23000,'여가·여행','영화','a'],[25,'out','joint',180000,'주거·관리비','관리비','a'],[18,'out','joint',52000,'식비','외식','b']]
 .forEach(([b,type,kind,amount,cat,memo,by],i)=>D.set('entries/s'+i,{type,...(kind?{kind,pay:['신용카드','간편결제','체크카드','','현금','계좌이체','신용카드'][i],...(i===6?{inst:3}:{}),...(i===1?{auto:true}:{})}:{}),amount,cat,memo,by,date:day(b),at:100-i}));
const pv=new Date(t.getFullYear(),t.getMonth()-1,1),pd=d=>pv.getFullYear()+'-'+String(pv.getMonth()+1).padStart(2,'0')+'-'+String(d).padStart(2,'0');
[[1,62000,'장보기','장보기'],[1,20000,'약속','저녁 약속'],[1,9000,'카페·간식','카페'],[20,140000,'식비','외식']].forEach(([d,amount,cat,memo],i)=>D.set('entries/p'+i,{type:'out',kind:'joint',amount,cat,memo,by:'a',pay:'신용카드',date:pd(d),at:i}));
window.DEMO={use:async k=>k==='db'?db:null};window.CODE='미리보기에는 초대 코드가 없어요';window.BOOT=Promise.resolve();}
