// 저장소 연결: Firestore를 가계부 화면이 쓰는 db 모양으로 감싼다
{const $=s=>document.querySelector(s);
const ls={get:k=>{try{return localStorage.getItem(k)}catch{return null}},set:(k,v)=>{try{localStorage.setItem(k,v)}catch{}}};
const PID=/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/,HOME=/^[a-z0-9]{24}$/;
const parse=c=>{const [p,h]=String(c||'').trim().split('.');return PID.test(p)&&HOME.test(h||'')?{p,h}:null};
const fresh=()=>[...crypto.getRandomValues(new Uint8Array(24))].map(b=>(b%36).toString(36)).join('');
let n=0,done;
async function open({p,h},check){
 const app=firebase.initializeApp({projectId:p},'a'+n++),fs=app.firestore();
 if(!check)await fs.enablePersistence({synchronizeTabs:true}).catch(()=>{});
 const base=`homes/${h}/`;
 if(check)try{await Promise.race([fs.doc(base+'settings/main').get({source:'server'}),new Promise((_,r)=>setTimeout(()=>r({code:'timeout'}),12000))])}finally{app.delete()}
 // 오프라인이면 서버 응답을 기다리지 않는다. 기기에 저장돼 있다가 연결되면 올라간다
 const soon=w=>{let late=false;w.catch(e=>{if(late)dispatchEvent(new CustomEvent('latefail',{detail:e}))});return Promise.race([w,new Promise(r=>setTimeout(()=>{late=true;r()},1500))])};
 const meta={includeMetadataChanges:true};
 const doc=r=>({id:r.id,set:d=>soon(r.set(d)),delete:()=>soon(r.delete()),onSnapshot:(f,e)=>r.onSnapshot(meta,f,e)});
 return {doc:x=>doc(fs.doc(base+x)),collection:c=>{const r=fs.collection(base+c);return {doc:i=>doc(i?r.doc(i):r.doc()),onSnapshot:(f,e)=>r.onSnapshot(meta,f,e)}}};
}
const tell=e=>({'permission-denied':'저장소가 접근을 막았어요. 규칙을 붙여 넣고 게시했는지 확인해 주세요. 방금 게시했다면 1분 뒤 다시 눌러 주세요.','not-found':'데이터베이스를 찾지 못했어요. 프로젝트 ID와 Firestore Database를 확인해 주세요.'})[e?.code]||'연결하지 못했어요. 인터넷과 프로젝트 ID, 데이터베이스를 만들었는지 확인해 주세요.';
async function join(t,form){
 const err=form.querySelector('.err'),b=form.querySelector('.main');
 b.disabled=true;err.textContent='연결하는 중이에요';
 try{await open(t,true);ls.set('home',t.p+'.'+t.h);location.reload()}catch(e){err.textContent=tell(e);b.disabled=false}
}
// 안드로이드 앱 안에서 열리면 카드 알림 기록과 같은 가계부를 쓴다
const A=window.GagyebuApp;
if(A&&!parse(ls.get('home'))&&parse(A.code()))ls.set('home',A.code());
window.CODE=ls.get('home');if(A&&parse(window.CODE))A.connect(window.CODE);
const ready=new Promise(r=>done=r);
async function save({filename,data}){
 if(A)return A.save(filename.replace('가계부','gagyebu'),data);
 const file=new File([data],filename.replace('가계부','gagyebu'),{type:'text/csv'});
 if(matchMedia('(pointer:coarse)').matches&&navigator.canShare?.({files:[file]}))return navigator.share({files:[file]});
 const a=document.createElement('a');a.href=URL.createObjectURL(file);a.download=file.name;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),60000);
}
window.claude={use:async k=>k==='db'?ready:k==='downloads'?{save}:null};
window.BOOT=new Promise(go=>{
 const t=parse(window.CODE);
 if(t){open(t).then(d=>{done(d);go()});return}
 $('#load').hidden=true;$('#setup').hidden=false;
 let h=ls.get('newhome');if(!HOME.test(h||'')){h=fresh();ls.set('newhome',h)}
 const rules=`rules_version = '2';\nservice cloud.firestore {\n  match /databases/{database}/documents {\n    match /homes/${h}/{doc=**} {\n      allow read, write: if true;\n    }\n  }\n}`;
 $('#rules').textContent=rules;
 const show=m=>{$('#make').hidden=!m;$('#pick').hidden=m;ls.set('making',m?'1':'');scrollTo(0,0)};show(ls.get('making')==='1');
 $('#mk').onclick=()=>show(true);$('#bk').onclick=()=>show(false);
 $('#rc').onclick=async()=>{try{await navigator.clipboard.writeText(rules);$('#rc').textContent='복사했어요'}catch{$('#rc').textContent='위 내용을 길게 눌러 복사해 주세요'}};
 $('#jf').onsubmit=e=>{e.preventDefault();const c=parse($('#jc').value);c?join(c,$('#jf')):$('#jf .err').textContent='초대 코드가 맞지 않아요. 받은 코드를 그대로 붙여 넣어 주세요.'};
 $('#nf').onsubmit=e=>{e.preventDefault();const p=$('#pid').value.trim();PID.test(p)?join({p,h},$('#nf')):$('#nf .err').textContent='프로젝트 ID는 영문 소문자, 숫자, 하이픈으로 되어 있어요. 프로젝트 이름과 다를 수 있어요.'};
});
if('serviceWorker' in navigator)navigator.serviceWorker.register('sw.js').catch(()=>{});
}
