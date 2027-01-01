// src/pals.svg에서 강아지·닭의 웃는 얼굴과 걱정하는 얼굴 네 칸을 pals.png로 만든다: node src/pals.js
const {chromium}=require('playwright'),fs=require('fs'),A=__dirname+'/',svg=fs.readFileSync(A+'pals.svg','utf8');
(async()=>{const b=await chromium.launch(),p=await b.newPage({viewport:{width:420,height:1248}});
const one=(n,hide)=>`<div class="c${n} ${hide}">${svg}</div>`;
await p.setContent('<style>*{margin:0}svg{display:block;width:420px;height:312px}.c0>svg>g:nth-of-type(2),.c1>svg>g:nth-of-type(1),.nosad .sad,.nojoy .joy{display:none}</style>'+one(0,'nosad')+one(1,'nosad')+one(0,'nojoy')+one(1,'nojoy'));
await p.screenshot({path:A+'pals.png',omitBackground:true});await b.close()})()
