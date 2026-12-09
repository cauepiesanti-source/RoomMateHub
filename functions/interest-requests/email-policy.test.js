"use strict";
const test=require("node:test"), assert=require("node:assert/strict");
const p=require("./email-policy");
const now=Date.UTC(2026,11,9,12), stamp=n=>({toMillis:()=>n});
const r={tenantId:"t",listingId:"l",ownerId:"o",generationId:"g",status:"APPROVED",
    contactExpiresAt:stamp(now+86400000),expiresAt:stamp(now+7*86400000)};
const l={status:"ACTIVE",ownerId:"o"};
const job=p.newNotification("pair",r,{decidedAt:now,contactExpiresAt:now+86400000},stamp);
test("one deterministic document per generation; original deadline; no contact snapshot",()=>{
    assert.equal(p.outboxId("pair","g"),p.outboxId("pair","g"));
    assert.notEqual(p.outboxId("pair","g"),p.outboxId("pair","g2"));
    assert.equal(p.ms(job.contactExpiresAt),now+86400000);
    assert.equal(p.ms(job.purgeAt),now+14*86400000);
    assert.equal(job.attempts,0);assert.equal(job.email,undefined);
});
test("live eligibility excludes deleted, expired, changed generation and wrong tenant",()=>{
    assert.ok(p.eligible(job,r,l,now));
    for(const candidate of [null,{...l,status:"DELETING"},{...l,ownerId:"x"}]) assert.ok(!p.eligible(job,r,candidate,now));
    assert.ok(!p.eligible(job,r,l,now+86400000));
    assert.ok(!p.eligible(job,{...r,generationId:"other"},l,now));
    assert.ok(!p.eligible(job,{...r,tenantId:"other"},l,now));
});
test("lease prevents duplicate dispatch and terminal records never run",()=>{
    assert.ok(p.due(job,now));
    assert.ok(!p.due({...job,status:"PROCESSING",leaseUntil:stamp(now+120000),nextAttemptAt:stamp(now+120000)},now));
    for(const status of p.TERMINAL) assert.ok(!p.due({...job,status},now));
});
test("rolling quota counts all reservations; releases at exact boundary",()=>{
    let times=[];
    for(let i=0;i<280;i++){const q=p.quotaReservation(times,now);assert.ok(q.allowed);times=q.values;}
    assert.deepEqual(p.quotaReservation(times,now),{allowed:false,next:now+86400000});
    assert.ok(p.quotaReservation(times,now+86400000).allowed);
});
test("verified ambiguous retries and abandoned reservations are bounded",()=>{
    const a={...job,attempts:1,uncertainSince:stamp(now),priorUncertainSince:null,payloadHash:"h",
        idempotencyVersion:p.IDEMPOTENCY_VERSION};
    const retry=p.outcome(a,{kind:"ambiguous",code:"TIMEOUT"},now,stamp);
    assert.equal(retry.status,"RETRY");assert.equal(p.ms(retry.nextAttemptAt),now+2000);
    assert.equal(p.ms(retry.uncertainSince),now);
    assert.equal(p.outcome({...a,attempts:3},{kind:"ambiguous",code:"TIMEOUT"},now,stamp).status,"UNCERTAIN");
    assert.equal(p.stopReason({...a,status:"PROCESSING"},now+120000),null);
    assert.equal(p.stopReason({...a,status:"PROCESSING"},now+p.WINDOW_MS)[0],"UNCERTAIN");
    assert.equal(p.stopReason({...a,idempotencyVersion:null},now+1)[1],"UNVERIFIED_IDEMPOTENCY");
    assert.equal(p.outcome({...a,priorUncertainSince:stamp(now)},{kind:"permanent",code:"HTTP_401"},now,stamp).status,"UNCERTAIN");
    assert.equal(p.outcome({...a,priorUncertainSince:stamp(now)},{kind:"duplicate"},now,stamp).status,"ACCEPTED");
    assert.equal(p.outcome({...a,priorUncertainSince:stamp(now)},{kind:"duplicate"},now+p.WINDOW_MS,stamp).status,"UNCERTAIN");
    assert.equal(p.outcome(a,{kind:"duplicate"},now,stamp).status,"UNCERTAIN");
});
test("definite failures and rate limits do not leave false ambiguity",()=>{
    const a={...job,attempts:1,uncertainSince:stamp(now),priorUncertainSince:null};
    assert.equal(p.outcome(a,{kind:"permanent",code:"HTTP_401"},now,stamp).status,"FAILED");
    const retry=p.outcome(a,{kind:"retry",code:"HTTP_429",retryAfterMs:90000},now,stamp);
    assert.equal(retry.uncertainSince,null);assert.equal(p.ms(retry.nextAttemptAt),now+90000);
    assert.equal(p.outcome({...a,attempts:3},{kind:"retry",code:"HTTP_429"},now,stamp).status,"FAILED");
});

test("429 cannot discard previous uncertainty or extend the deduplication window",()=>{
    const a={...job,attempts:2,uncertainSince:stamp(now),priorUncertainSince:stamp(now),
        idempotencyVersion:p.IDEMPOTENCY_VERSION,payloadHash:"h"};
    const retry=p.outcome(a,{kind:"retry",code:"HTTP_429"},now+2000,stamp);
    assert.equal(retry.status,"RETRY");assert.equal(p.ms(retry.uncertainSince),now);
    assert.equal(retry.payloadHash,"h");
    assert.equal(p.outcome(a,{kind:"retry",code:"HTTP_429",retryAfterMs:p.WINDOW_MS},now,stamp).status,"UNCERTAIN");
});
