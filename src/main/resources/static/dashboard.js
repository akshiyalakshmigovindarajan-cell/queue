const domain=document.body.dataset.domain;
const jwt=localStorage.getItem('jwt');
if(!jwt||localStorage.getItem('domain')!==domain) location='login.html?domain='+domain;

const $=i=>document.getElementById(i);
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const fmt=t=>{if(!t)return '';const [h,m]=t.split(':');return (h%12||12)+':'+m+' '+(h>=12?'PM':'AM')};
const ft=d=>d?new Date(d).toLocaleTimeString('en-IN',{hour:'2-digit',minute:'2-digit',second:'2-digit'}):'-';
const badge={WAITING:'secondary',CALLED:'success',DONE:'dark',SKIPPED:'warning',CANCELLED:'danger',EXPIRED:'danger'};
const order={CALLED:0,WAITING:1,DONE:2,SKIPPED:2,CANCELLED:2,EXPIRED:2};
function logout(){localStorage.clear();location='login.html?domain='+domain}

async function api(url,method='GET',body){
 const r=await fetch(url,{method,headers:{'Authorization':'Bearer '+jwt,'Content-Type':'application/json'},body:body?JSON.stringify(body):undefined});
 if(r.status==401||r.status==403){logout();return null}
 const j=await r.json();
 if(!r.ok){alert(j.message);return null}
 return j;
}

$('app').innerHTML=`
<div class="d-flex justify-content-between mb-3"><h4 id="title"></h4><button class="btn btn-outline-danger btn-sm" onclick="logout()">Logout</button></div>
<div id="info" class="alert alert-info"></div>
<div class="card card-body mb-3 border-success"><div class="row g-2 align-items-center">
 <div class="col-md-4"><label class="small text-muted">Counter / Service</label><select id="cs" class="form-select" onchange="refresh()"></select></div>
 <div class="col-md-5"><div id="now"></div><div id="next" class="text-muted"></div></div>
 <div class="col-md-3 text-md-end"><button id="mainBtn" class="btn btn-success btn-lg" onclick="mainAction()">Call Next</button></div>
</div></div>
<div id="nots"></div>
<table class="table table-bordered bg-white align-middle"><thead><tr><th>Token</th><th>Name</th><th>Service</th><th>Allotted Time</th><th>Status</th><th>Called Time</th><th>Actions</th></tr></thead><tbody id="rows"></tbody></table>
<h6 class="mt-3">Upcoming appointments (next days)</h6>
<table class="table table-bordered bg-white"><thead><tr><th>Date</th><th>Token</th><th>Name</th><th>Service</th><th>Time Slot</th></tr></thead><tbody id="up"></tbody></table>
<div class="card card-body"><h6>Add walk-in</h6><div class="row g-2">
 <div class="col-md-4"><input id="wn" class="form-control" placeholder="Name"></div>
 <div class="col-md-3"><input id="wp" class="form-control" placeholder="Phone (10 digits)"></div>
 <div class="col-md-3"><select id="ws" class="form-select"></select></div>
 <div class="col-md-2"><button class="btn btn-primary w-100" onclick="walkin()">Add</button></div></div></div>
<div id="cancelModal" style="display:none;position:fixed;inset:0;background:rgba(0,0,0,.5);z-index:9999">
 <div class="card p-3" style="max-width:400px;margin:100px auto">
  <h6>Cancel Token - Receptionist</h6>
  <label class="small">Why cancel?</label>
  <select id="cancelReason" class="form-select mb-2"><option value="LATE">Arrived Late</option><option value="NO_SHOW">Failed to Come / No Show</option></select>
  <label class="small">What to do next?</label>
  <select id="cancelType" class="form-select mb-3"><option value="TODAY">Check Today Again</option><option value="TOMORROW">Check Tomorrow</option><option value="PERMANENT">Permanently Cancel</option></select>
  <div class="d-flex gap-2"><button class="btn btn-danger flex-fill" onclick="submitCancel()">Confirm Cancel</button><button class="btn btn-secondary flex-fill" onclick="closeCancel()">Close</button></div>
 </div>
</div>`;

let nowTok=null,nextTok=null;

async function refresh(){
 const d=await api('/api/staff/queue'); if(!d) return;
 const list=[...d.tokens].sort((a,b)=>(order[a.status]-order[b.status])||(b.emergency-a.emergency)||(a.id-b.id));
 const sid=+$('cs').value;
 nowTok=list.find(t=>t.status=='CALLED'&&t.serviceId==sid)||null;
 nextTok=list.find(t=>t.status=='WAITING'&&t.serviceId==sid)||null;
 const svcName=$('cs').selectedOptions[0]?$('cs').selectedOptions[0].text:'';
 const waitSvc=list.filter(t=>t.status=='WAITING'&&t.serviceId==sid).length;
 $('title').textContent=d.branch+' - Receptionist Dashboard';
 $('info').innerHTML=`Waiting (all services): <b>${d.waiting}</b> | Waiting for ${esc(svcName)}: <b>${waitSvc}</b> | Average service time: <b>${d.avgMinutes.toFixed(1)} min</b>`;
 $('now').innerHTML=nowTok?`Now serving: <b>${esc(nowTok.tokenNo)}</b> - ${esc(nowTok.name)} <small class="text-muted">(Counter ${nowTok.counter}, called at ${ft(nowTok.calledAt)})</small>`:'No one is being served for this service';
 $('next').innerHTML=nextTok?`Next: <b>${esc(nextTok.tokenNo)}</b> - ${esc(nextTok.name)}`:'No one is waiting for this service';
 const b=$('mainBtn');
 if(nowTok){b.textContent='SERVED & Call Next';b.className='btn btn-success btn-lg';b.disabled=false}
 else{b.textContent='Call Next';b.className='btn btn-primary btn-lg';b.disabled=!nextTok}
 $('nots').innerHTML=d.notifications.filter(n=>n.target=='STAFF').slice(0,5).map(n=>`<div class="alert alert-warning py-1">🔔 ${esc(n.message)}</div>`).join('');
 $('rows').innerHTML=list.map(t=>`<tr><td><b>${esc(t.tokenNo)}</b>${t.emergency?' <span class="badge bg-danger">EMG</span>':''}</td><td>${esc(t.name)}<br><small class="text-muted">${esc(t.phone)}</small></td><td>${esc(t.serviceName)}</td><td>${t.emergency?'Immediate':fmt(t.allottedStartTime)+' - '+fmt(t.allottedEndTime)}</td><td><span class="badge bg-${badge[t.status]}">${t.status}</span>${t.status=='CALLED'?'<br><small>Counter '+t.counter+'</small>':''}</td><td>${ft(t.calledAt)}</td><td><button class="btn btn-sm btn-primary" ${t.status!='WAITING'?'disabled':''} onclick="act('call',${t.id})">CALLING</button> <button class="btn btn-sm btn-success" ${t.status!='CALLED'?'disabled':''} onclick="act('finish',${t.id})">SERVED</button> <button class="btn btn-sm btn-warning" ${t.status!='WAITING'&&t.status!='CALLED'?'disabled':''} onclick="act('skip',${t.id})">NO-SHOW</button> <button class="btn btn-sm btn-danger" ${t.status!='WAITING'&&t.status!='CALLED'?'disabled':''} onclick="openCancel(${t.id})">CANCEL</button></td></tr>`).join('')||'<tr><td colspan="7" class="text-center">No tokens today</td></tr>';
 $('up').innerHTML=(d.upcoming||[]).map(t=>`<tr><td>${esc(t.tokenDate)}</td><td><b>${esc(t.tokenNo)}</b></td><td>${esc(t.name)}<br><small class="text-muted">${esc(t.phone)}</small></td><td>${esc(t.serviceName)}</td><td>${fmt(t.allottedStartTime)} - ${fmt(t.allottedEndTime)}</td></tr>`).join('')||'<tr><td colspan="5" class="text-center">No upcoming appointments</td></tr>';
}

async function act(a,id){await api('/api/staff/'+a+'/'+id,'POST');refresh()}
let cancelId=null;
function openCancel(id){cancelId=id;$('cancelModal').style.display='block';}
function closeCancel(){cancelId=null;$('cancelModal').style.display='none';}
async function submitCancel(){if(!cancelId) return; await api('/api/staff/cancel-by-receptionist/'+cancelId,'POST',{reason:$('cancelReason').value,cancelType:$('cancelType').value}); closeCancel(); refresh();}
function mainAction(){ if(nowTok) act('finish',nowTok.id); else if(nextTok) act('call',nextTok.id); }

async function walkin(){
 await api('/api/staff/walkin','POST',{name:$('wn').value,phone:$('wp').value,serviceId:+$('ws').value});
 $('wn').value=$('wp').value='';refresh();
}

(async()=>{
 const s=await (await fetch('/api/services?sector='+domain)).json();
 const opts=s.map(x=>`<option value="${x.id}">${x.name}</option>`).join('');
 $('cs').innerHTML=opts;$('ws').innerHTML=opts;
 refresh();setInterval(refresh,5000);
})();