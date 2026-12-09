const assert=require('node:assert/strict');
const {createRequire}=require('node:module'), path=require('node:path');
const req=createRequire(path.resolve('functions/interest-requests/index.js'));
assert.equal(process.env.GCLOUD_PROJECT,'demo-roommatehub');assert.match(process.env.FIRESTORE_EMULATOR_HOST,/^127\.0\.0\.1:\d+$/);
const F=req('./index'), {getFirestore,Timestamp}=req('firebase-admin/firestore'),{pairId}=req('./policy'), db=getFirestore();
(async()=>{const batch=db.batch(), uid='tenant',owner='owner', listingId='x', expired=Timestamp.fromMillis(1);
 for(let i=0;i<220;i++){batch.set(db.collection('interestRequests').doc('expired-'+i),{generationId:'gen-'+i,expiresAt:expired,listingId:'stale'});}
 batch.set(db.doc('users/'+uid),{accountType:'Tenant',personalData:{firstName:'A',lastName:'B'}});
 batch.set(db.doc('users/'+owner),{accountType:'Owner'});
 const future=Timestamp.fromMillis(Date.now()+86400000);
 for(let i=0;i<55;i++){const id=listingId+i;batch.set(db.doc('listings/'+id),{ownerId:owner,status:'ACTIVE'});batch.set(db.doc('interestRequests/'+pairId(uid,id)),{tenantId:uid,ownerId:owner,listingId:id,status:'PENDING',generationId:'g',createdAt:Timestamp.now(),expiresAt:future});}
 await batch.commit();const tx=db.runTransaction.bind(db);let n=0;db.runTransaction=(...args)=>++n===2?Promise.reject(Error('interrupted-sweep')):tx(...args);
 try{await assert.rejects(F.cleanupExpiredInterests.run({}),/interrupted-sweep/);}finally{db.runTransaction=tx;}
 const q=db.collection('interestRequests').where('expiresAt','<=',expired);assert.equal((await q.get()).size,120);
 await F.cleanupExpiredInterests.run({});assert.equal((await q.get()).size,0);
 for(const [name,u] of [['listOwnerInterests',owner],['listTenantInterests',uid]]){
 const page=cursor=>F[name].run({auth:{uid:u,token:{email_verified:true}},data:{cursor}});const a=await page(null);assert.equal(a.rows.length,50);const b=await page(a.next);assert.equal(b.rows.length,5);assert.equal(b.next,null);assert.equal(new Set([...a.rows,...b.rows].map(x=>x.requestId)).size,55);}
 console.log('PASS 220 expired records, failure after first 100, resumed sweep; 55 live records with tied expiries, two pages per role');
})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>db.terminate());