// 온라인이면 최신 파일을, 느리거나 끊기면 저장해 둔 파일을 쓴다
const C='gagyebu-1',F=['./','index.html','boot.js','firebase-app-compat.js','firebase-firestore-compat.js','manifest.webmanifest','icon-192.png','icon-512.png','apple-touch-icon.png'];
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(F)))});
self.addEventListener('activate',e=>e.waitUntil((async()=>{for(const k of await caches.keys())if(k.startsWith('gagyebu-')&&k!==C)await caches.delete(k);await clients.claim()})()));
self.addEventListener('fetch',e=>{
 if(e.request.method!=='GET'||new URL(e.request.url).origin!==location.origin||e.request.url.includes('.apk'))return;
 e.respondWith((async()=>{const c=await caches.open(C),old=await c.match(e.request,{ignoreSearch:true});
  const net=fetch(e.request).then(r=>{if(r.ok)c.put(e.request,r.clone());return r});
  if(!old)return net;net.catch(()=>{});
  return Promise.race([net.catch(()=>old),new Promise(r=>setTimeout(()=>r(old),2500))])})())});
