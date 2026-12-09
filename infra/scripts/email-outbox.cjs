const fixtureKey = require('node:crypto').randomUUID();
const fixturePassword = require('node:crypto').randomUUID();
const assert=require('node:assert/strict'),req=require('node:module').createRequire(require('node:path').resolve('functions/interest-requests/index.js'));
assert.equal(process.env.GCLOUD_PROJECT,'demo-roommatehub');for(const k of ['FIRESTORE_EMULATOR_HOST','FIREBASE_AUTH_EMULATOR_HOST'])assert.match(process.env[k],/^127\.0\.0\.1:\d+$/);
const F=req('./index'),{getFirestore,Timestamp:T}=req('firebase-admin/firestore'),db=getFirestore(),auth=req('firebase-admin/auth').getAuth(),q=db.collection('emailOutbox'),quota=db.doc('emailOutboxControl/rollingQuota'),p=req('./email-policy'),{makeWorker,recover,purge}=req('./email-outbox');
const uid='t',email='fixture@example.test',d=s=>db.doc(s),id='a',run=(name,user,data)=>F[name].run({auth:{uid:user,token:{email_verified:true}},data});
(async()=>{await auth.createUser({uid,email,emailVerified:true,password:fixturePassword});await d('users/t').set({accountType:'Tenant',personalData:{firstName:'A',lastName:'B'}});await d('users/o').set({accountType:'Owner'});await d('listings/a').set({ownerId:'o',status:'ACTIVE'});
const pair=req('./policy').pairId(uid,id),request=d('interestRequests/'+pair);async function create(){await run('manifestInterest','t',{listingId:id,consentVersion:1});return {requestId:pair,generationId:(await request.get()).get('generationId')}}
let a=await create();await run('cancelInterest','t',a);assert((await q.get()).empty);a=await create();const decide=decision=>run('decideInterest','o',{...a,decision});await decide('REJECTED');assert((await q.get()).empty);await request.delete();await d('interestRejections/'+pair).delete();a=await create();
const results=await Promise.allSettled([decide('APPROVED'),decide('APPROVED')]);assert.equal(results.filter(r=>r.status==='fulfilled').length,1);assert.equal((await q.get()).size,1);await request.delete();a=await create();await decide('APPROVED');assert.equal((await q.get()).size,2);
const ref=q.doc(p.outboxId(pair,a.generationId)),original=(await ref.get()).data(),saved=(await request.get()).data();const reset=async()=>{await ref.set(original);await quota.set({attemptTimes:[]})};
let posts=0;const worker=result=>makeWorker({db,auth,getKey:()=>fixtureKey,send:async()=>{posts++;return result}});let ok=worker({kind:'accepted',messageId:'demo'});await Promise.all([ok.process(ref,1),ok.process(ref,1)]);assert.equal(posts,1);
for(const [kind,code,status] of [['ambiguous','HTTP_503','UNCERTAIN'],['ambiguous','NETWORK_OR_TIMEOUT','UNCERTAIN'],['permanent','HTTP_401','FAILED'],['retry','HTTP_429','RETRY']]){await reset();const n=posts,w=worker({kind,code});await w.process(ref,1);await w.process(ref,1);assert.equal(posts,n+(kind==='ambiguous'?3:1));assert.equal((await ref.get()).get('status'),status);assert.equal((await request.get()).get('status'),'APPROVED');}
await reset();await ref.update({attempts:2});await worker({kind:'retry',code:'HTTP_429'}).process(ref,1);assert.equal((await ref.get()).get('status'),'FAILED');
await reset();const past=T.fromMillis(Date.now()-130000);await ref.update({status:'PROCESSING',attempts:1,nextAttemptAt:past,leaseUntil:past,uncertainSince:past});await recover(db);assert.equal((await ref.get()).get('status'),'UNCERTAIN');await ref.update({purgeAt:past});await purge(db);assert(!(await ref.get()).exists);
await reset();const second=q.doc('quota-test');await second.set(original);await quota.set({attemptTimes:Array(279).fill(Date.now())});const n=posts;await Promise.all([ok.process(ref,1),ok.process(second,1)]);assert.equal(posts,n+1);assert.equal((await quota.get()).get('attemptTimes').length,280);
for(const mode of ['unverified','disabled','missing','deleting','deleted','expired']){await reset();await auth.updateUser(uid,{emailVerified:mode!=='unverified',disabled:mode==='disabled'});if(mode==='missing')await auth.deleteUser(uid);if(mode==='deleting')await d('listings/a').update({status:'DELETING'});if(mode==='deleted')await d('listings/a').delete();if(mode==='expired')await request.update({contactExpiresAt:past});const n=posts;await ok.process(ref,1);assert.equal(posts,n);if(mode==='missing')await auth.createUser({uid,email,emailVerified:true,password:fixturePassword});await d('listings/a').set({ownerId:'o',status:'ACTIVE'});await request.set(saved);}
for(const mode of ['duplicate','lease-in','lease-out','recipient','payload','429']){
 await reset();let i=0;let start;let now=Date.now();
 const options={db,auth,getKey:()=>fixtureKey,clock:()=>now,pause:async ms=>{now+=ms;},send:async()=>{
   i++;if(i===1){start=(await ref.get()).get('uncertainSince').toMillis();
    if(mode.startsWith('lease'))throw Error('simulated crash');
    if(mode==='recipient')await auth.updateUser(uid,{email:'changed@example.test'});
    if(mode==='payload')await d('listings/a').update({buildingName:'Changed'});
    return {kind:'ambiguous',code:'TIMEOUT'};}
   assert.equal((await ref.get()).get('uncertainSince').toMillis(),start);
   return mode==='429'?{kind:'retry',code:'HTTP_429'}:{kind:'duplicate',code:'DUPLICATE_PARAMETER'};
 }};
 const w=makeWorker(options);
 if(mode.startsWith('lease')){await assert.rejects(w.process(ref,1));now+=mode==='lease-in'?125000:610000;await w.process(ref,1);}
 else await w.process(ref,1);
 const record=(await ref.get()).data();console.log('mode',mode,record.status,record.lastErrorCode);
 assert.equal(record.status,['duplicate','lease-in'].includes(mode)?'ACCEPTED':mode==='429'?'RETRY':'UNCERTAIN');
 if(mode==='429')assert.equal(record.uncertainSince.toMillis(),start);
 assert.equal(i,['recipient','payload','lease-out'].includes(mode)?1:2);
 await auth.updateUser(uid,{email,emailVerified:true});await d('listings/a').set({ownerId:'o',status:'ACTIVE'});
}
const sign=await fetch('http://'+process.env.FIREBASE_AUTH_EMULATOR_HOST+'/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=demo',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({email,password:fixturePassword,returnSecureToken:true})});const token=(await sign.json()).idToken;assert(token);
for(const collection of ['emailOutbox','emailOutboxControl']){await d(collection+'/existing').set({fixture:true});for(const t of [null,token])for(const [verb,key] of [['GET','existing'],['PATCH','new'],['PATCH','existing'],['DELETE','existing']]){const r=await fetch('http://'+process.env.FIRESTORE_EMULATOR_HOST+'/v1/projects/demo-roommatehub/databases/(default)/documents/'+collection+'/'+key,{method:verb,headers:{'Content-Type':'application/json',...(t?{Authorization:'Bearer '+t}:{})},...(verb==='PATCH'?{body:'{"fields":{"fixture":{"booleanValue":true}}}'}:{})});assert.equal(r.status,403);}}
console.log('PASS emulator transactions, outbox, quota race, expiry, lease, retention, eligibility and 16 client rule checks');
})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>db.terminate());
