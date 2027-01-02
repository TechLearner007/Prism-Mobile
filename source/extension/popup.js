const api=globalThis.browser||globalThis.chrome;
const input=document.getElementById("url"),send=document.getElementById("send"),status=document.getElementById("status");
function sync(){try{const u=new URL(input.value);if(!["http:","https:","ftp:","ftps:"].includes(u.protocol))throw 0;send.href="prism-mobile://capture?url="+encodeURIComponent(u.href);status.textContent="The app will ask you to confirm the download.";}catch{send.removeAttribute("href");status.textContent="Enter a direct HTTP(S) or FTP(S) URL.";}}
input.addEventListener("input",sync);
(async()=>{try{const [tab]=await api.tabs.query({active:true,currentWindow:true});if(tab&&tab.url){input.value=tab.url;sync();}}catch{} })();
