"""src/에서 설치형 웹앱 docs/를 만든다: python3 src/build.py"""
import base64,json,re,shutil
from pathlib import Path
A=Path(__file__).parent;R=A.parent;W=R/'docs';s=(A/'index.html').read_text()
def r(a,b):
    global s
    assert s.count(a)==1,(s.count(a),a[:60]);s=s.replace(a,b)
s=re.sub(r'<meta name="claude:search".*?>\n','',s);
r("im.src='PALS'","im.src='data:image/png;base64,"+base64.b64encode((A/'pals.png').read_bytes()).decode()+"'")
r('<style>','''<meta name="robots" content="noindex"><meta name="theme-color" content="#ffdcbd">
<link rel="manifest" href="manifest.webmanifest"><link rel="icon" href="pair-192.png"><link rel="apple-touch-icon" href="pair-180.png">
<meta name="apple-mobile-web-app-title" content="공동가계부"><style>''')
# 색은 light-dark(밝은 색,어두운 색)으로 적어 두고, 밝은 색은 늘, 어두운 색은 강제로 뒤집힌 화면(html.forced)에서만 쓴다
m=re.search(r':root\{color-scheme:only light;(.*?)\}\n',s);v=re.findall(r'(--\w+):light-dark\((.*?),(.*?)\)',m[1])
css=lambda n:';'.join(f'{x[0]}:{x[n]}' for x in v)
s=s.replace(m[0],f':root{{color-scheme:only light;{css(1)}}}\nhtml.forced{{color-scheme:dark;{css(2)}}}\n')
r('</style>','''#setup{max-width:600px;padding-block:32px 80px}#setup>div{display:grid;gap:16px}#setup h2{font-size:28px}#setup ol{padding-left:22px;margin:0;display:grid;gap:14px}#setup a{color:var(--blue)}
pre{background:var(--field);padding:12px;border-radius:18px;overflow-x:auto;font-size:13px;user-select:all}
.file{position:relative;min-height:44px;display:grid;place-items:center;background:var(--field);border-radius:18px;font-family:'Jua','Pretendard Variable',sans-serif}.file{color:inherit;text-decoration:none}.file[hidden]{display:none}.file input{position:absolute;inset:0;opacity:0;height:100%}.file:focus-within{outline:2px solid var(--act)}
</style>''')
r('<section id="start"',(A/'setup.html').read_text()+'<section id="start"')
r('전체 내역 CSV로 받기</button>','''전체 내역 CSV로 받기</button>
 <label class="file">CSV에서 내역 가져오기<input id="imp" type="file" accept=".csv,text/csv"></label>
 <button type="button" id="inv">배우자에게 초대 코드 보내기</button><p class="soft">코드를 아는 사람은 누구나 가계부를 보고 고칠 수 있어요. 배우자에게만 보내고, 폰을 바꿀 때를 위해 따로 보관해 두세요.</p>
 <button type="button" id="alm" hidden>카드 알림 자동 기록</button><a class="file" id="apk" href="gagyebu-alrim.apk" download>안드로이드 앱 받기</a><p class="soft" id="apkt">가계부와 카드 알림 자동 기록이 함께 들어 있는 앱이에요. 설치한 뒤 초대 코드를 넣으세요.</p><a class="file" id="apn" href="gagyebu-alrim.apk" hidden>새 버전 받기</a>
 <button type="button" id="out" class="del">이 기기에서 연결 끊기</button>''')
r("({invalid_argument:'이 가계부에 쓸 권한이 없어요. 만든 사람에게 편집 권한을 부탁해 주세요.',quota_exceeded:'저장 공간이 가득 찼어요. 오래된 내역을 지워 주세요.'})","({'permission-denied':'저장소가 접근을 막았어요. Firebase 규칙을 확인해 주세요.','resource-exhausted':'오늘 쓸 수 있는 무료 한도를 넘었어요. 내일 다시 시도해 주세요.'})")
r('가계부를 아직 불러오지 못했어요. 인터넷 연결과 로그인을 확인해 주세요.','인터넷에 연결되지 않았어요. 새로 적은 내역은 이 기기에 저장했다가 연결되면 올려요.')
r('연결이 끊겼어요. 페이지를 새로 열어 주세요.','가계부에 연결할 수 없어요. Firebase 규칙이 바뀌지 않았는지 확인해 주세요.')
r('hot?.ready?hot.ready(start):start(hot?.data);',(A/'extra.js').read_text().replace('APPV',re.search(r'versionCode="(\d+)"',(R/'android/AndroidManifest.xml').read_text())[1])+'window.BOOT.then(()=>start());')
r('<script>{\n','<script src="firebase-app-compat.js"></script><script src="firebase-firestore-compat.js"></script><script src="boot.js"></script>\n<script>{\n')
(W/'index.html').write_text(s)
for f in('boot.js','sw.js'):shutil.copy(A/f,W/f)
(W/'manifest.webmanifest').write_text(json.dumps({'name':'공동가계부','short_name':'공동가계부','lang':'ko','start_url':'./','scope':'./','display':'standalone','background_color':'#ffdcbd','theme_color':'#ffdcbd','icons':[{'src':f'pair-{n}.png','sizes':f'{n}x{n}','type':'image/png','purpose':p} for n in(192,512) for p in('any','maskable')]},ensure_ascii=False,indent=1))
# Claude 대화창 옆에 띄우는 한 파일짜리 미리보기. 저장소에는 올리지 않는다
i=s.index('<meta name="robots"');j=s.index('<style>',i)
s=s[:i]+'<meta name="claude:search" content="설치형 공유 가계부 앱의 화면 미리보기. 예시 내역으로 한 달 달력에서 날짜별 지출과 수입 기록, 월별 합계, 공동지출과 개인지출을 눌러 볼 수 있다. Preview of a shared household budget app with sample data.">\n'+s[j:]
r('<title>공동가계부</title>','<title>가계부 미리보기</title>')
r('<script src="firebase-app-compat.js"></script><script src="firebase-firestore-compat.js"></script><script src="boot.js"></script>','<script>'+(A/'preview.js').read_text()+'</script>')
r('<main class="wrap" id="app" hidden>','<p class="wrap soft" style="padding-top:12px">미리보기예요. 예시 내역이라 실제 가계부에는 저장되지 않아요.</p>\n<main class="wrap" id="app" hidden>')
s=s.replace('window.claude','window.DEMO')
r(' href="gagyebu-alrim.apk" download','');r(' href="gagyebu-alrim.apk" hidden',' hidden')
(R/'preview').mkdir(exist_ok=True);(R/'preview/index.html').write_text(s)
