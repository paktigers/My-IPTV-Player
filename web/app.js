var $=function(i){return document.getElementById(i)},acc,items=[],cats={},cat='',kind,m=0,four=false,slot=0,players=[],fe=false,apk,upText='Check for update';
var HOURS={'Every launch':0,'Daily':24,'Weekly':168,'Manual':1e9},NAMES={live:'TV Channels',vod:'Movies',series:'TV Shows',fav:'Favourites'};
function store(k,v){try{if(v===undefined)return JSON.parse(localStorage.getItem(k));localStorage.setItem(k,JSON.stringify(v))}catch(e){return null}}
function db(mode,fn){return new Promise(function(ok){try{var o=indexedDB.open('iptv',1);o.onupgradeneeded=function(){o.result.createObjectStore('c')};o.onerror=function(){ok()};o.onsuccess=function(){var r=fn(o.result.transaction('c',mode).objectStore('c'));r.onsuccess=function(){ok(r.result)};r.onerror=function(){ok()}}}catch(e){ok()}})}
function show(id){['mode','login','home','browse','settings','play'].forEach(function(s){$(s).hidden=s!==id});var f=$(id).querySelector('.tiles button,input,button');if(f)f.focus()}
function setMode(v){store('mode',v);start()}
function start(){if(!store('mode'))return show('mode');document.body.className=store('mode')==='tv'?'tv':'';acc=store('acc');acc?home():show('login')}
function method(n){m=n;$('fx').hidden=n!==0;$('m3u').hidden=$('epg').hidden=n!==1;$('portal').hidden=$('mac').hidden=n!==2;['tx','tm','ts'].forEach(function(x,j){$(x).className=j===n?'on':''})}
function say(t){$('msg').textContent=t;show('login')}
function get(url){return fetch(url).then(function(r){if(!r.ok)throw new Error('Server returned HTTP '+r.status);return r.text()},function(){throw new Error('Cannot reach the server. Check the URL, port and internet')})}
function api(q){return get(acc.host+'/player_api.php?username='+encodeURIComponent(acc.user)+'&password='+encodeURIComponent(acc.pass)+q).then(JSON.parse)}
function signIn(){$('msg').textContent='Signing in...';
if(m===2){acc={portal:$('portal').value.trim(),mac:$('mac').value.trim().toUpperCase()};token='';return fetchData('live').then(function(){store('acc',acc);store('info',null);$('msg').textContent='';home()}).catch(function(e){say(e.message)})}
if(m){acc={m3u:$('m3u').value.trim(),epg:$('epg').value.trim()};xml=null;return parse().then(function(){store('acc',acc);home()}).catch(function(e){say(e.message)})}
var h=$('host').value.trim().replace(/\/(player_api|get)\.php.*$/,'').replace(/\/+$/,'');if(!/^https?:\/\//.test(h))h='http://'+h;acc={host:h,user:$('user').value.trim(),pass:$('pass').value.trim()};
api('').then(function(d){var u=d.user_info;if(!u||!+u.auth)return say('The server rejected the username or password');if(u.status!=='Active')return say('Account status: '+u.status);store('info',u);store('acc',acc);$('msg').textContent='';home()}).catch(function(e){say(e.message)})}
function date(t){return+t?new Date(t*1000).toLocaleDateString('en-GB',{day:'numeric',month:'short',year:'numeric'}):'Unlimited'}
function stats(el,rows){$(el).innerHTML='';rows.forEach(function(r){var d=document.createElement('div'),s=document.createElement('span'),b=document.createElement('b');s.className='mu';s.textContent=r[0];b.textContent=r[1];d.appendChild(s);d.appendChild(b);$(el).appendChild(d)})}
function rows(){var u=store('info');if(acc.portal)return[['Playlist type','MAC portal'],['MAC address',acc.mac]];if(acc.m3u||!u)return[['Playlist type','M3U (no account details)']];var left=+u.exp_date?Math.max(0,Math.ceil((u.exp_date*1000-Date.now())/864e5))+' days left':'No expiry';
return[['Username',u.username||acc.user],['Status',u.status],['Expires',date(u.exp_date)],['Remaining',left],['Connections',(u.active_cons||0)+' of '+(u.max_connections||'?')]]}
function home(){show('home');stats('info',rows());if(acc.host)api('').then(function(d){if(d.user_info){store('info',d.user_info);stats('info',rows())}}).catch(function(){})}
function parse(){return get(acc.m3u).then(function(t){var hd=t.slice(0,2000).match(/(?:url-tvg|x-tvg-url)="([^",]+)/);store('epgurl',hd&&hd[1]);var cur,all={live:[],vod:[],series:[]},n=0;t.split(/\r?\n/).forEach(function(l){if(l.indexOf('#EXTINF')===0){var g=l.match(/group-title="([^"]*)"/),lg=l.match(/tvg-logo="([^"]*)"/);var id=l.match(/tvg-id="([^"]*)"/);cur={tvg:id&&id[1],name:l.slice(l.lastIndexOf(',')+1),cat:g?g[1]:'Other',logo:lg&&lg[1]}}else if(cur&&l&&l[0]!=='#'){cur.url=l.trim();all[/\/movie\//.test(l)?'vod':/\/series\//.test(l)?'series':'live'].push(cur);cur=null;n++}});
if(!n)throw new Error('No channels found in this playlist');return Promise.all(Object.keys(all).map(function(k){var c={};all[k].forEach(function(i){c[i.cat]=i.cat});return db('readwrite',function(s){return s.put({t:Date.now(),cats:c,items:all[k]},k)})})).then(function(){return all})})}
function fetchData(k){if(acc.portal)return new Promise(function(ok){var t=k==='live'?'itv':k,c={};stk('type='+t+'&action='+(k==='live'?'get_genres':'get_categories')).forEach(function(g){if(g.id!=='*')c[g.id]=g.title});
var d={t:Date.now(),cats:c,items:k==='live'?stk('type=itv&action=get_all_channels').data.map(function(x){return{name:x.name,cat:x.tv_genre_id,id:x.id,k:'live',cmd:x.cmd,logo:pic(x.logo)}}):page(k,'',1)};db('readwrite',function(o){return o.put(d,k)});ok(d)});
if(acc.m3u)return parse().then(function(a){var c={};a[k].forEach(function(i){c[i.cat]=i.cat});return{cats:c,items:a[k]}});
var p={live:'get_live',vod:'get_vod',series:'get_series'}[k];return Promise.all([api('&action='+p+'_categories'),api('&action='+(k==='series'?'get_series':p+'_streams'))]).then(function(r){var c={};r[0].forEach(function(x){c[x.category_id]=x.category_name});
var d={t:Date.now(),cats:c,items:r[1].map(function(s){return{name:s.name,logo:s.stream_icon||s.cover,cat:s.category_id,k:k,id:s.stream_id,series:s.series_id,ext:s.container_extension}})};db('readwrite',function(o){return o.put(d,k)});return d})}
function open_(k){kind=k;render(k,{cats:{},items:[]});$('title').textContent=NAMES[k]+' · loading...';
db('readonly',function(o){return o.get(k)}).then(function(c){var age=HOURS[store('every')||'Daily']*36e5;if(c&&Date.now()-c.t<age)return render(k,c);
return fetchData(k).then(function(d){if(kind===k)render(k,d)}).catch(function(e){if(c)render(k,c);$('title').textContent=e.message})})}
function render(k,d){kind=k;cats=d.cats;items=d.items;cat='';gd=rc=false;$('gd').textContent='TV guide: off';$('rec').textContent='Record: off';$('gd').hidden=k!=='live';$('rec').hidden=!(k==='live'&&window.Android);$('q').value='';$('title').textContent=NAMES[k];if($('browse').hidden)show('browse');$('cats').innerHTML='';
[['','All']].concat(Object.keys(cats).map(function(x){return[x,cats[x]]})).forEach(function(c){var b=document.createElement('button');b.textContent=c[1];if(!c[0])b.className='on';b.onclick=function(){cat=c[0];[].forEach.call($('cats').children,function(x){x.className=''});b.className='on';if(acc.portal&&kind!=='live'&&kind!=='fav')return load(c[0],1);draw()};$('cats').appendChild(b)});draw();if(items.length)$('cats').firstChild.focus()}
function urlOf(i){if(i.cmd)return stk('type='+(i.k==='vod'?'vod':'itv')+'&action=create_link&cmd='+encodeURIComponent(i.cmd)+(i.ep?'&series='+i.ep:'')).cmd.split(' ').pop();if(i.url)return i.url;var t={live:'live',vod:'movie',series:'series'}[i.k],ext=i.k==='live'?(store('fmt')==='MPEG-TS'?'ts':'m3u8'):i.ext;return acc.host+'/'+t+'/'+encodeURIComponent(acc.user)+'/'+encodeURIComponent(acc.pass)+'/'+i.id+'.'+ext}
function btn(t,fn,logo){var b=document.createElement('button'),a=document.createElement('span'),n=document.createElement('span');a.className='art';a.textContent=t.replace('★ ','').charAt(0);n.textContent=t;if(logo){var g=new Image();g.onload=function(){a.textContent='';a.appendChild(g)};g.src=logo}b.appendChild(a);b.appendChild(n);b.onclick=fn;$('list').appendChild(b)}
function key(i){return i.url||(i.cmd&&i.cmd+(i.ep||''))||i.k+i.id+'-'+i.series}
function favAt(i){return(store('fav')||[]).map(key).indexOf(key(i))}
function draw(){var q=$('q').value.toLowerCase();$('list').innerHTML='';items.filter(function(i){return(!cat||String(i.cat)===cat)&&i.name.toLowerCase().indexOf(q)>-1}).slice(0,300).forEach(function(i){btn((favAt(i)>-1?'★ ':'')+i.name,function(){if(i.next)return load(i.cat,i.next);if(gd)return guide(i);if(rc)return record(i);if(fe){var f=store('fav')||[],n=favAt(i);n>-1?f.splice(n,1):f.push(i);store('fav',f);return draw()}i.series?episodes(i):play(i)},i.logo)})}
function episodes(s){if(acc.portal)return seasons(s);api('&action=get_series_info&series_id='+s.series).then(function(d){$('list').innerHTML='';Object.keys(d.episodes||{}).forEach(function(n){d.episodes[n].forEach(function(e){btn('S'+n+' · '+e.title,function(){play({name:e.title,k:'series',id:e.id,ext:e.container_extension})},s.logo)})});var f=$('list').firstChild;if(f)f.focus()}).catch(function(e){$('title').textContent=e.message})}
function favs(){render('fav',{cats:{},items:store('fav')||[]})}
function editFav(){fe=!fe;$('fe').textContent='Save favourite: '+(fe?'on':'off')}
function toggle4(){four=!four;if(!four)stop();$('multi').textContent='4 screens: '+(four?'on':'off')}
function play(i){var url=urlOf(i);if(window.Android&&!four)return Android.play(url);var p=$('play'),n=four?slot:0;if(!p.children.length)for(var x=0;x<(four?4:1);x++){var d=document.createElement('div');d.className='cell';d.innerHTML='<video autoplay playsinline controls></video><span></span>';p.appendChild(d)}
p.className=four?'four':'';var cell=p.children[n],v=cell.querySelector('video'),label=cell.querySelector('span');if(players[n])players[n].destroy();players[n]=null;label.textContent=i.name;v.muted=n>0;v.onerror=function(){label.textContent=i.name+': this stream did not play'};
if(/\.m3u8/.test(url)&&window.Hls&&Hls.isSupported()){var h=players[n]=new Hls();h.on(Hls.Events.ERROR,function(e,d){if(d.fatal)label.textContent=i.name+': error '+(d.response?d.response.code:d.details)});h.loadSource(url);h.attachMedia(v)}else v.src=url;
[].forEach.call(p.children,function(c,j){c.className='cell'+(four&&j===n?' on':'')});if(four)slot=(slot+1)%4;p.hidden=false;$('browse').hidden=true;v.focus()}
function stop(){players.forEach(function(h){if(h)h.destroy()});players=[];slot=0;$('play').innerHTML=''}
function cycle(k,list,def){store(k,list[(list.indexOf(store(k)||def)+1)%list.length]);settings(k)}
function settings(focus){show('settings');stats('acct',rows().concat(acc.m3u?[]:[['Server',acc.host||acc.portal]]));$('opts').innerHTML='';
[['every','Update data',store('every')||'Daily',function(){cycle('every',Object.keys(HOURS),'Daily')}],
['now','Refresh data now','Clears saved lists',function(){db('readwrite',function(o){return o.clear()}).then(home)}],
['fmt','Live stream format',store('fmt')||'HLS',function(){cycle('fmt',['HLS','MPEG-TS'],'HLS')}],
['mode','Screen mode',store('mode')==='tv'?'TV':'Phone',function(){store('mode',store('mode')==='tv'?'phone':'tv');document.body.className=store('mode')==='tv'?'tv':'';settings('mode')}],
['fav','Clear favourites',(store('fav')||[]).length+' saved',function(){store('fav',[]);settings('fav')}],
['up','App version 1.0.'+VERSION,upText,function(){update(true)}],
['recs','Recordings',window.Android?JSON.parse(Android.recordings()).length+' saved':'Android only',function(){if(window.Android)render('fav',{cats:{},items:JSON.parse(Android.recordings())});$('title').textContent='Recordings'}],
['del','Delete recordings','Frees storage',function(){if(window.Android){Android.deleteRecordings();settings('del')}}],
['out','Sign out','Remove this account',function(){db('readwrite',function(o){return o.clear()});store('acc',null);store('info',null);store('fav',[]);acc=null;show('login')}]
].forEach(function(o){var b=document.createElement('button'),v=document.createElement('b');b.textContent=o[1];v.textContent=o[2];b.appendChild(v);b.onclick=o[3];$('opts').appendChild(b);if(o[0]===focus)b.focus()})}
function update(manual){if(apk&&manual&&window.Android)return Android.update(apk);
get('https://api.github.com/repos/'+REPO+'/releases/latest').then(JSON.parse).then(function(r){if(+r.tag_name.slice(1)<=VERSION)upText='Up to date';else{var a=r.assets.filter(function(x){return/\.apk$/.test(x.name)})[0];apk=a&&a.browser_download_url;upText=window.Android?'Install '+r.tag_name:r.tag_name+' available on GitHub'}}).catch(function(){upText='Update check failed'}).then(function(){if(!$('settings').hidden)settings('up')})}
function back(){if(!$('play').hidden){$('play').hidden=true;$('browse').hidden=false;if(!four)stop();$('q').focus();return true}
if(!$('browse').hidden||!$('settings').hidden){stop();kind=null;home();return true}return false}
document.addEventListener('keydown',function(e){var k=e.keyCode;if(k===10009||k===461||k===27){e.preventDefault();return back()}
if(k<37||k>40)return;var a=document.activeElement;if(a.tagName==='INPUT'&&(k===37||k===39))return;e.preventDefault();
var r=a.getBoundingClientRect(),best,score=1e9;[].forEach.call(document.querySelectorAll('button,input'),function(x){if(x===a||!x.offsetParent)return;var s=x.getBoundingClientRect(),dx=s.left-r.left,dy=s.top-r.top,d=k===37?-dx:k===39?dx:k===38?-dy:dy,o=Math.abs(k%2?dy:dx);if(d>5&&d+o*3<score){score=d+o*3;best=x}});if(best){best.focus();best.scrollIntoView({block:'nearest'})}});
var gd=false,rc=false,token='';
function call(q){var t=acc.portal.replace(/\/(c\/?)?$/,''),u=t+(/stalker_portal/.test(t)?'/server/load.php':'/portal.php')+'?'+q+'&JsHttpRequest=1-xml';try{return JSON.parse(Android.stalker(u,acc.mac,token)).js}catch(e){return null}}
function stk(q){if(!token){var h=call('type=stb&action=handshake');if(!h||!h.token)throw new Error('Portal did not accept this URL or MAC address');token=h.token;call('type=stb&action=get_profile')}var r=call(q);if(!r){token='';throw new Error('Portal request failed. Try again')}return r}
function guideMode(){gd=!gd;rc=false;$('gd').textContent='TV guide: '+(gd?'on':'off');$('rec').textContent='Record: off'}
function recMode(){if(rc){Android.stopRecord();rc=false}else{rc=true;gd=false;$('gd').textContent='TV guide: off'}$('rec').textContent=rc?'Pick a channel (press again to stop)':'Record: off'}
function record(i){try{var u=i.id?urlOf(i).replace(/\.m3u8$/,'.ts'):urlOf(i);Android.record(u,i.name)}catch(e){$('title').textContent=e.message}}
function text(s){try{return decodeURIComponent(escape(atob(s)))}catch(e){return s}}
function hm(t){return new Date(t*1000).toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'})}
function pic(u){if(!u)return'';if(/^http/.test(u))return u;return u.charAt(0)==='/'?acc.portal.replace(/^(https?:\/\/[^\/]+).*/,'$1')+u:''}
function page(k,c,p){var out=[],more=false;for(var n=p;n<p+4;n++){var r=stk('type='+k+'&action=get_ordered_list&category='+(c||'*')+'&sortby=added&p='+n);(r.data||[]).forEach(function(x){out.push({name:x.name,logo:pic(x.screenshot_uri),cat:c||x.category_id,id:x.id,k:k,cmd:k==='vod'?x.cmd:null,series:k==='series'?x.id:null})});more=n*r.max_page_items<r.total_items;if(!more)break}if(more)out.push({name:'Load more',cat:c,next:p+4,k:k,id:'more'});return out}
function load(c,p){try{var add=page(kind,c,p);items=p>1?items.filter(function(x){return!x.next}).concat(add):add;draw()}catch(e){$('title').textContent=e.message}}
function seasons(s){try{$('list').innerHTML='';stk('type=series&action=get_ordered_list&movie_id='+encodeURIComponent(s.id)+'&p=1').data.forEach(function(x){(x.series||[]).forEach(function(n){var t=x.name+' · Episode '+n;btn(t,function(){play({name:t,k:'vod',cmd:x.cmd,ep:n})},s.logo)})});var f=$('list').firstChild;if(f)f.focus()}catch(e){$('title').textContent=e.message}}
function stamp(s){var m=/(\d{4})(\d\d)(\d\d)(\d\d)(\d\d)(\d\d)\s*([+-]\d\d)?(\d\d)?/.exec(s);return m?Date.parse(m[1]+'-'+m[2]+'-'+m[3]+'T'+m[4]+':'+m[5]+':'+m[6]+(m[7]?m[7]+':'+m[8]:'Z'))/1000:0}
var xml=null;
function epg(i){if(acc.portal)return new Promise(function(ok){ok(stk('type=itv&action=get_short_epg&ch_id='+i.id+'&size=8').map(function(e){return{a:e.start_timestamp,b:e.stop_timestamp,t:e.name}}))});
if(acc.host)return api('&action=get_short_epg&limit=8&stream_id='+i.id).then(function(d){return(d.epg_listings||[]).map(function(e){return{a:e.start_timestamp,b:e.stop_timestamp,t:text(e.title)}})});
var u=acc.epg||store('epgurl');if(!u)return Promise.reject(new Error('This playlist has no EPG URL'));
return(xml?Promise.resolve(xml):get(u).then(function(t){return xml=t})).then(function(t){var re=/<programme\s([^>]*)>([\s\S]*?)<\/programme>/g,m,out=[],now=Date.now()/1000;while((m=re.exec(t))&&out.length<8){if(m[1].indexOf('channel="'+i.tvg+'"')<0)continue;var a=stamp((/start="([^"]*)/.exec(m[1])||[])[1]),b=stamp((/stop="([^"]*)/.exec(m[1])||[])[1]),n=/<title[^>]*>([^<]*)/.exec(m[2]);if(b>now)out.push({a:a,b:b,t:n?n[1].replace(/&amp;/g,'&'):''})}return out})}
function guide(i){$('title').textContent='Loading guide...';epg(i).then(function(l){$('list').innerHTML='';$('title').textContent=l.length?'Guide · '+i.name:'No guide data for '+i.name;btn('▶ Watch '+i.name,function(){play(i)},i.logo);l.forEach(function(e){btn(hm(e.a)+' - '+hm(e.b)+'  '+e.t,function(){},'')});$('list').firstChild.focus()}).catch(function(e){$('title').textContent=e.message})}
if(window.Android)$('ts').hidden=false;
start();update(false);
