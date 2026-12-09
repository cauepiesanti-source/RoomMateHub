"use strict";
const test=require("node:test"),assert=require("node:assert/strict");
const {Timestamp}=require("firebase-admin/firestore");
const {makeWorker}=require("./email-outbox");
const p=require("./email-policy");

// Minimal serialized transaction fake. Real Firestore/emulator concurrency,
// trigger delivery and IAM must also be validated before deploy.
function fixture({send, user, listing, start, jobPatch={}}={}) {
    let now=Date.UTC(2026,11,9,12);
    if(start!==undefined) now=start;
    const stamp=Timestamp.fromMillis;
    const r={tenantId:"t",listingId:"l",ownerId:"o",generationId:"g",
        status:"APPROVED",expiresAt:stamp(now+7*86400000),contactExpiresAt:stamp(now+86400000)};
    const job=p.newNotification("pair",r,{decidedAt:now,contactExpiresAt:now+86400000},stamp);
    const map=new Map([
        ["emailOutbox/id",{...job,...jobPatch}],
        ["interestRequests/pair",r],
        ["listings/l",listing||{status:"ACTIVE",ownerId:"o",buildingName:"Edifício A"}],
        ["users/t",{accountType:"Tenant",personalData:{firstName:"Teste"}}]
    ]);
    const read=ref=>{
        const value=map.get(ref.path);
        return {data:()=>value,get:key=>key.split(".").reduce((o,k)=>o?.[k],value)};
    };
    const db={collection:name=>({doc:id=>{
        const ref={path:name+"/"+id};ref.get=async()=>read(ref);return ref;
    }}),getAll:async(...refs)=>refs.map(read)};
    let tail=Promise.resolve();
    db.runTransaction=fn=>{
        const task=tail.then(async()=>{
            const writes=[];
            const tx={get:async ref=>read(ref),getAll:async(...refs)=>refs.map(read),
                update:(ref,patch)=>writes.push(()=>map.set(ref.path,{...map.get(ref.path),...patch})),
                set:(ref,value)=>writes.push(()=>map.set(ref.path,value))};
            const result=await fn(tx);
            writes.forEach(w=>w());
            return result;
        });tail=task.catch(()=>{});return task;
    };
    let calls=0;
    const worker=makeWorker({db,auth:{getUser:async()=>user||{email:"test@example.invalid",emailVerified:true}},
        getKey:()=>"fake-key",clock:()=>now,pause:async delay=>{now+=delay;},
        send:async payload=>{calls++;return send?send(payload,calls,map):{kind:"accepted",messageId:"m"};}});
    const ref=db.collection("emailOutbox").doc("id");
    return {worker,ref,map,job:()=>map.get(ref.path),calls:()=>calls,advance:ms=>{now+=ms;}};
}
test("duplicate/concurrent dispatch has one reservation and one POST",async()=>{
    const f=fixture();
    await Promise.all([f.worker.process(f.ref,1),f.worker.process(f.ref,1)]);
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),1);assert.equal(f.job().status,"ACCEPTED");
    assert.equal(f.map.get("emailOutboxControl/rollingQuota").attemptTimes.length,1);
});
test("unverified account and deleting listing are never sent",async()=>{
    for(const config of [{user:{email:"test@example.invalid",emailVerified:false}},
        {listing:{ownerId:"o",status:"DELETING"}}]){
        const f=fixture(config);await f.worker.process(f.ref,1);
        assert.equal(f.calls(),0);assert.equal(f.job().status,"CANCELLED");
    }
});
test("ambiguous retries use lowercase key, identical payload and stop at three",async()=>{
    const bodies=[];
    const f=fixture({send:async payload=>{bodies.push(payload);return {kind:"ambiguous",code:"NETWORK_OR_TIMEOUT"};}});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),3);assert.equal(f.job().status,"UNCERTAIN");
    assert.equal(bodies.length,3);
    assert.deepEqual(bodies[0].headers,{idempotencyKey:"g"});
    assert.deepEqual(bodies[0],bodies[1]);assert.deepEqual(bodies[1],bodies[2]);
    assert.ok(!JSON.stringify(f.job()).includes("test@example.invalid"));
    assert.equal(f.map.get("emailOutboxControl/rollingQuota").attemptTimes.length,3);
    await f.worker.process(f.ref,1);assert.equal(f.calls(),3);
});
test("payload changes after ambiguity prohibit another POST",async()=>{
    const f=fixture({send:async(payload,n,map)=>{
        map.set("listings/l",{ownerId:"o",status:"ACTIVE",buildingName:"Edifício B"});
        return {kind:"ambiguous",code:"TIMEOUT"};
    }});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),1);assert.equal(f.job().status,"UNCERTAIN");
});
test("rate limiting keeps approval and waits until next eligible dispatch",async()=>{
    const f=fixture({send:async(payload,n)=>n===1?{kind:"retry",code:"HTTP_429"}:{kind:"accepted",messageId:"m"}});
    await f.worker.process(f.ref,1);
    assert.equal(f.job().status,"RETRY");assert.equal(f.calls(),1);
    await f.worker.process(f.ref,1);assert.equal(f.calls(),1);
    f.advance(60000);await f.worker.process(f.ref,1);
    assert.equal(f.calls(),2);assert.equal(f.job().status,"ACCEPTED");
    assert.equal(f.map.get("interestRequests/pair").status,"APPROVED");
});
test("expired lease beyond idempotency window is never resent",async()=>{
    const start=Date.UTC(2026,11,9,12), stamp=Timestamp.fromMillis;
    const f=fixture({start,jobPatch:{status:"PROCESSING",attempts:1,
        nextAttemptAt:stamp(start-1),leaseUntil:stamp(start-1),uncertainSince:stamp(start-600001),
        idempotencyVersion:p.IDEMPOTENCY_VERSION,payloadHash:"h"}});
    await f.worker.process(f.ref,1);assert.equal(f.calls(),0);assert.equal(f.job().status,"UNCERTAIN");
});
test("local quota blocks POST and does not spend attempt",async()=>{
    const start=Date.UTC(2026,11,9,12);
    const f=fixture({start});f.map.set("emailOutboxControl/rollingQuota",{attemptTimes:Array(280).fill(start-3600000)});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),0);assert.equal(f.job().status,"RETRY");assert.equal(f.job().attempts,0);
});

test("lost response then duplicate confirms prior acceptance without inventing message ID",async()=>{
    const bodies=[];
    const f=fixture({send:async(payload,n)=>{
        bodies.push(payload);
        return n===1?{kind:"ambiguous",code:"NETWORK_OR_TIMEOUT"}:{kind:"duplicate",code:"DUPLICATE_PARAMETER"};
    }});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),2);assert.deepEqual(bodies[0],bodies[1]);
    assert.equal(f.job().status,"ACCEPTED");assert.equal(f.job().providerMessageId,null);
    assert.equal(f.job().lastErrorCode,"IDEMPOTENT_DUPLICATE");
    await f.worker.process(f.ref,1);assert.equal(f.calls(),2);
});
test("unexpected duplicate on first attempt is uncertain, not accepted",async()=>{
    const f=fixture({send:async()=>({kind:"duplicate",code:"DUPLICATE_PARAMETER"})});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),1);assert.equal(f.job().status,"UNCERTAIN");
});
test("429 after ambiguity preserves original window and never retries outside it",async()=>{
    const f=fixture({send:async(payload,n)=>n===1?{kind:"ambiguous",code:"HTTP_503"}:{kind:"retry",code:"HTTP_429"}});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),2);assert.equal(f.job().status,"RETRY");
    assert.equal(p.ms(f.job().uncertainSince),Date.UTC(2026,11,9,12));
    f.advance(p.WINDOW_MS);await f.worker.process(f.ref,1);
    assert.equal(f.calls(),2);assert.equal(f.job().status,"UNCERTAIN");
});
test("abandoned legacy reservation without verified lowercase version is never resent",async()=>{
    const start=Date.UTC(2026,11,9,12),stamp=Timestamp.fromMillis;
    const f=fixture({start,jobPatch:{status:"PROCESSING",attempts:1,
        nextAttemptAt:stamp(start-1),leaseUntil:stamp(start-1),uncertainSince:stamp(start-120000),payloadHash:"old"}});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),0);assert.equal(f.job().lastErrorCode,"UNVERIFIED_IDEMPOTENCY");
});
test("expired lease with verified version but changed payload is never resent",async()=>{
    const start=Date.UTC(2026,11,9,12),stamp=Timestamp.fromMillis;
    const f=fixture({start,jobPatch:{status:"PROCESSING",attempts:1,
        nextAttemptAt:stamp(start-1),leaseUntil:stamp(start-1),uncertainSince:stamp(start-120000),
        idempotencyVersion:p.IDEMPOTENCY_VERSION,payloadHash:"different"}});
    await f.worker.process(f.ref,1);
    assert.equal(f.calls(),0);assert.equal(f.job().status,"UNCERTAIN");
});
test("retry after lease recovery uses the same key and original window",async()=>{
    // Simulate an interruption after reservation and before settling the POST.
    const bodies=[];
    const f=fixture({send:async(payload,n)=>{
        bodies.push(payload);
        if(n===1) throw new Error("simulated interruption");
        return {kind:"duplicate",code:"DUPLICATE_PARAMETER"};
    }});
    await assert.rejects(f.worker.process(f.ref,1));
    assert.equal(f.job().status,"PROCESSING");
    f.advance(p.LEASE_MS-1);await f.worker.process(f.ref,1);assert.equal(f.calls(),1);
    f.advance(1);await f.worker.process(f.ref,1);
    assert.equal(f.calls(),2);assert.deepEqual(bodies[0],bodies[1]);
    assert.equal(f.job().status,"ACCEPTED");
});
