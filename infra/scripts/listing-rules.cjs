const fixturePassword = require('node:crypto').randomUUID();
const assert=require('node:assert/strict');
const {createRequire}=require('node:module'),path=require('node:path');
const req=createRequire(path.resolve('functions/interest-requests/index.js'));
for(const key of ['GCLOUD_PROJECT','FIRESTORE_EMULATOR_HOST','FIREBASE_AUTH_EMULATOR_HOST'])assert(key==='GCLOUD_PROJECT'?process.env[key]==='demo-roommatehub':/^127\.0\.0\.1:\d+$/.test(process.env[key]));
const F=req('./index'),{getAuth}=req('firebase-admin/auth'),{getFirestore}=req('firebase-admin/firestore');
const db=getFirestore(),auth=getAuth(),root='projects/demo-roommatehub/databases/(default)/documents';
const url='http://'+process.env.FIRESTORE_EMULATOR_HOST+'/v1/'+root+':commit';
function encode(v){if(typeof v==='string')return {stringValue:v};if(typeof v==='number')return {integerValue:String(v)};if(Array.isArray(v))return {arrayValue:{values:v.map(encode)}};return {mapValue:{fields:fields(v)}};}function fields(v){return Object.fromEntries(Object.entries(v).map(([k,v])=>[k,encode(v)]));}
(async()=>{await auth.createUser({uid:'owner',email:'owner@example.test',emailVerified:true,password:fixturePassword});await db.doc('users/owner').set({accountType:'Owner'});
const login=await fetch('http://'+process.env.FIREBASE_AUTH_EMULATOR_HOST+'/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=demo',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({email:'owner@example.test',password:fixturePassword,returnSecureToken:true})});const {idToken}=await login.json();assert(idToken);
const name=root+'/listings/l',send=async(write,expected=200)=>{const r=await fetch(url,{method:'POST',headers:{Authorization:'Bearer '+idToken,'Content-Type':'application/json'},body:JSON.stringify({writes:[write]})});assert.equal(r.status,expected,(await r.text()).slice(0,500));};
const time=f=>({fieldPath:f,setToServerValue:'REQUEST_TIME'});
const initial={ownerId:'owner',status:'CREATING',revision:0,lastMutationId:'m0',imagePaths:[],buildingName:'Test',address:{cep:'12345678',state:'SP',city:'Test',neighborhood:'A',street:'B',number:'1',complement:''},pricing:{rentMonthlyCents:100,condominiumMonthlyCents:0,propertyTaxMonthlyCents:0},totalMonthlyCents:100,propertyAgeYears:1,areaSquareMeters:30,parkingSpaces:'NONE',bedrooms:'ONE',bathrooms:'ONE',description:'Test'};
const create=()=>send({update:{name,fields:fields(initial)},currentDocument:{exists:false},updateTransforms:[time('createdAt'),time('updatedAt')]}); const update=(obj,status=200)=>send({update:{name,fields:fields(obj)},updateMask:{fieldPaths:Object.keys(obj)},updateTransforms:[time('updatedAt')]},status);
await create();await send({delete:name});await create();await update({status:'ACTIVE',revision:1});await update({revision:2,description:'Edited'});await send({delete:name},403);await update({status:'DELETING',revision:2},403);await update({status:'DELETING',revision:3});await update({status:'ACTIVE',revision:4},403);await send({delete:name},403);
assert((await F.finalizeListingDeletion.run({auth:{uid:'owner',token:{email_verified:true}},data:{listingId:'l'}})).ok);
console.log('PASS verified client listing create, compensation, activate, edit, revision check, mark, blocked direct deletion and callable finalization');})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>db.terminate());