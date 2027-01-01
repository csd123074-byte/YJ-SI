// 설치형 웹앱에만 있는 설정: 초대 코드, CSV 가져오기, 연결 끊기
addEventListener('latefail',e=>toast(why(e.detail)));
{const A=window.GagyebuApp,k=$('#apk'),t=$('#apkt'),now=()=>t.textContent=A.status()+(A.version()<APPV?' 새 버전이 있어요. 아래에서 받아 설치하세요.':'');
 if(A){$('#apn').hidden=!(A.version()<APPV);k.hidden=true;$('#alm').hidden=false;$('#alm').onclick=()=>A.openAlarm();$('#set').addEventListener('click',now);document.addEventListener('visibilitychange',now);now()}}
$('#inv').onclick=async()=>{try{if(window.GagyebuApp)window.GagyebuApp.share(window.CODE);else if(navigator.share&&matchMedia('(pointer:coarse)').matches)await navigator.share({text:window.CODE});else{await navigator.clipboard.writeText(window.CODE);$('#inv').textContent='초대 코드를 복사했어요'}}catch(e){if(e?.name!=='AbortError')$('#gf .err').textContent='초대 코드: '+window.CODE}};
$('#out').onclick=()=>{if(confirm('이 기기에서 연결을 끊을까요? 내역은 지워지지 않지만, 다시 들어오려면 초대 코드가 필요해요.')){window.GagyebuApp?.connect('');localStorage.removeItem('home');location.reload()}};
function parseCsv(t){const R=[[]];let v='',q=false;t=t.replace(/^\ufeff/,'');
 for(let i=0;i<t.length;i++){const c=t[i];if(q){if(c==='"'){if(t[i+1]==='"'){v+='"';i++}else q=false}else v+=c}
  else if(c==='"')q=true;else if(c===','){R.at(-1).push(v);v=''}else if(c==='\n'){R.at(-1).push(v);v='';R.push([])}else if(c!=='\r')v+=c}
 R.at(-1).push(v);return R.filter(r=>r.length>1)}
const hash=s=>{let a=5381,b=52711;for(const c of s){const k=c.codePointAt(0);a=a*33^k;b=b*31^k}return (a>>>0).toString(36)+(b>>>0).toString(36)};
$('#imp').onchange=async ev=>{const f=ev.target.files[0],err=$('#gf .err');ev.target.value='';if(!f)return;
 const K={'공동지출':'joint','개인지출':'own','수입':''},R=parseCsv(await f.text()),H=R.shift()||[];
 const I=['날짜','종류','금액','분류','메모','사람'].map(h=>H.indexOf(h));
 if(I.includes(-1))return err.textContent='이 가계부에서 받은 CSV 파일이 아니에요.';
 const ip=H.indexOf('결제 방법'),ii=H.indexOf('할부 개월');
 const seen={},ids=Object.fromEntries(members.map(m=>[m.name,m.id]));let ok=0,bad=0;err.textContent='가져오는 중이에요';
 try{for(const r of R){const [date,t,a,cat,memo0,name]=I.map(i=>r[i]),amount=Number(a),memo=memo0?.replace(/^'(?=[=+\-@])/,'')||'';
  if(!(t in K)||!/^\d{4}-\d\d-\d\d$/.test(date)||!(amount>0)||!name){bad++;continue}
  if(!ids[name]){const d=db.collection('members').doc();await d.set({name,at:Date.now()});ids[name]=d.id}
  const pay=K[t]&&r[ip]||'',inst=Number(r[ii])||1;
  const k=hash(r.join('|'));seen[k]=(seen[k]||0)+1;
  // 같은 파일을 두 번 가져와도 겹치지 않게 내용으로 id를 정한다
  await db.doc(`entries/csv-${k}-${seen[k]}`).set({type:K[t]?'out':'in',...(K[t]?{kind:K[t]}:{}),...(pay?{pay}:{}),...(pay&&inst>1?{inst}:{}),amount,cat,date,memo,by:ids[name],at:Date.parse(date)+ok});ok++}
  $('#sd').close();toast(`${ok}건을 가져왔어요`+(bad?`. ${bad}건은 읽지 못했어요`:''))}catch(e){err.textContent=why(e)}};
