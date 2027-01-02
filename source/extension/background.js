const api=globalThis.browser||globalThis.chrome;
if(api.contextMenus){
  api.runtime.onInstalled.addListener(()=>{try{api.contextMenus.create({id:"prism-send",title:"Send link to SpectraDown",contexts:["link"]});}catch{}});
  api.contextMenus.onClicked.addListener(async info=>{
    if(info.menuItemId!=="prism-send"||!info.linkUrl)return;
    try{const u=new URL(info.linkUrl);if(!["http:","https:","ftp:","ftps:"].includes(u.protocol))return;await api.tabs.create({url:"prism-mobile://capture?url="+encodeURIComponent(u.href)});}catch{}
  });
}
