const assert=require('node:assert/strict');
const req=require('node:module').createRequire(require('node:path').resolve('functions/interest-requests/index.js'));
assert.equal(process.env.GCLOUD_PROJECT,'demo-roommatehub');
for(const key of ['FIRESTORE_EMULATOR_HOST','FIREBASE_STORAGE_EMULATOR_HOST'])assert.match(process.env[key],/^127\.0\.0\.1:\d+$/);
const F=req('./index'),{getFirestore,Timestamp:T}=req('firebase-admin/firestore'), db=getFirestore();
const run=(name,uid,data={})=>F[name].run({auth:{uid,token:{email_verified:true}},data});
(async()=>{
const bucket=req('firebase-admin/storage').getStorage().bucket('demo-roommatehub.appspot.com');
const photo=bucket.file('listing-images/o/a/a.jpg');await photo.save(Buffer.from('test'));
for(const uid of ['o','o2','t','u'])await db.doc('users/'+uid).set({accountType:uid.startsWith('o')?'Owner':'Tenant',personalData:{firstName:uid,lastName:'Test',contactMethod:'Telefone',phone:'1234'}});
const l=db.doc('listings/a');await l.set({ownerId:'o',status:'ACTIVE',buildingName:'Casa',address:{city:'SP'},imagePaths:[photo.name]});
const t=T.now(), future=T.fromMillis(t.toMillis()+900000), base={listingId:'a',ownerId:'o',tenantId:'t',createdAt:t,expiresAt:future,generationId:'12345678-1234-1234-1234-123456789abc'};
const ref=i=>db.doc('interestRequests/'+String(i).padStart(64,'0'));const args=i=>({requestId:ref(i).id,generationId:base.generationId});
const batch=db.batch();for(let i=0;i<105;i++)batch.set(ref(i),{...base,status:i===1?'APPROVED':i===2?'REJECTED':'PENDING',...(i===1?{contactExpiresAt:future}:{}),...(i===3?{expiresAt:t}:{})});await batch.commit();
await db.doc('interestRejections/marker').set({listingId:'a'});
assert.equal((await run('getOwnerContact','t',args(1))).value,'1234');
await l.update({status:'DELETING',updatedAt:t});
await Promise.all(['getOwnerContact','cancelInterest','decideInterest','manifestInterest'].map((name,i)=>assert.rejects(run(name,i===2?'o':'t',i===3?{listingId:'a',consentVersion:1}:{...args(i===0?1:0),decision:'APPROVED'}),{code:'failed-precondition'})));
const original=db.runTransaction.bind(db);let n=0;db.runTransaction=(...args)=>++n===2?Promise.reject(Error('interrupted')):original(...args);
try{await assert.rejects(run('finalizeListingDeletion','o',{listingId:'a'}),/interrupted/)}finally{db.runTransaction=original}
assert((await l.get()).exists);const expiry=(await ref(0).get()).get('expiresAt').toMillis();
await photo.delete();assert.equal((await photo.exists())[0],false);
await Promise.all([run('finalizeListingDeletion','o',{listingId:'a'}),F.cleanupExpiredInterests.run({}).catch(async e=>{if((await l.get()).exists)throw e})]);await run('finalizeListingDeletion','o',{listingId:'a'});
assert(!(await l.get()).exists);assert(!(await db.doc('interestRejections/marker').get()).exists);
assert.equal((await ref(0).get()).get('expiresAt').toMillis(),expiry);assert.equal(expiry,t.toMillis()+7*86400000);
for(const [uid,fn,count] of [['t','listTenantInterests',104],['o','listOwnerInterests',104],['u','listTenantInterests',0],['o2','listOwnerInterests',0]]){
 let rows=[],cursor=null;do{const page=await run(fn,uid,{cursor});rows.push(...page.rows);cursor=page.next}while(cursor);
 assert.equal(rows.length,count);assert(rows.every(r=>r.listingDeleted&&r.title==='Casa'&&r.contactExpiresAt==null));if(count){for(const [i,status] of [[1,'APPROVED'],[2,'REJECTED']]){const r=rows.find(r=>r.requestId===ref(i).id);assert.equal(r.status,status);assert.equal(r.expiresAt,future.toMillis())}assert.equal(rows.filter(r=>r.status==='CLOSED').length,102);}
}
await ref(0).update({expiresAt:t});await F.cleanupExpiredInterests.run({});assert(!(await ref(0).get()).exists);
for (let iteration=0;iteration<3;iteration++){
 const id='race'+iteration, listing=db.doc('listings/'+id), r=ref(200+iteration);
 await listing.set({ownerId:'o',status:'ACTIVE',buildingName:'Corrida'});
 await r.set({...base,listingId:id,status:'PENDING'});
 const inputs={requestId:r.id,generationId:base.generationId};
 const [decision,cancel,mark]=await Promise.allSettled([
   run('decideInterest','o',{...inputs,decision:'APPROVED'}),run('cancelInterest','t',inputs),
   listing.update({status:'DELETING',updatedAt:req('firebase-admin/firestore').FieldValue.serverTimestamp()})]);
 assert.equal(mark.status,'fulfilled');assert(!(decision.status==='fulfilled' && cancel.status==='fulfilled'));
 await run('finalizeListingDeletion','o',{listingId:id});const result=await r.get();
 if(cancel.status==='fulfilled')assert(!result.exists);
 else {assert.equal(result.get('status'),decision.status==='fulfilled'?'APPROVED':'CLOSED');assert(result.get('listingDeleted'));}
}
console.log('PASS archived legacy histories, expired exclusion, access control, batches, interruption, concurrent cleanup, retained deadlines, photo and listing deletion');
})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>db.terminate());
