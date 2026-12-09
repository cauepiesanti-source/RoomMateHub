"use strict";
const { Timestamp, FieldPath } = require("firebase-admin/firestore");
const { getAuth } = require("firebase-admin/auth");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { defineSecret } = require("firebase-functions/params");
const { randomUUID, createHmac } = require("node:crypto");
const { setTimeout: sleep } = require("node:timers/promises");
const p = require("./email-policy");
const { approvalEmail } = require("./email-template");
const { sendEmail, TIMEOUT_MS } = require("./brevo");
const brevoKey = defineSecret("BREVO_API_KEY");
const stamp = Timestamp.fromMillis;
const SENDER = {name:"RoomMateHub",email:"cauepiesanti@gmail.com"};
const queue = db => db.collection("emailOutbox");
const quotaRef = db => db.collection("emailOutboxControl").doc("rollingQuota");
const same = (a,b) => a?.generationId === b?.generationId && a?.tenantId === b?.tenantId;
const safeAccount = user => !!user && !user.disabled && user.emailVerified === true &&
    typeof user.email === "string" && user.email.length <= 320 && user.email.includes("@");

function makeWorker({db, auth = getAuth(), getKey = () => brevoKey.value(), send = sendEmail,
    clock = Date.now, pause = sleep}) {
    async function claim(ref, expected) {
        // Auth is read immediately before the transaction; never use a client-supplied address.
        const initial = (await ref.get()).data();
        if (!initial || !p.due(initial,clock()) || initial.dispatchVersion !== expected) return null;
        let account;
        try { account = await auth.getUser(initial.tenantId); }
        catch (e) { if (e.code !== "auth/user-not-found") throw new Error("AUTH_LOOKUP_FAILED"); }
        const key = getKey();
        if (typeof key !== "string" || !key.trim()) throw new Error("EMAIL_SECRET_UNAVAILABLE");
        const token = randomUUID();
        return db.runTransaction(async tx => {
            const snap = await tx.get(ref), job = snap.data(), now = clock();
            if (!job || !same(job,initial) || job.dispatchVersion !== expected || !p.due(job,now)) return null;
            const stop = p.stopReason(job,now);
            if (stop) { tx.update(ref,p.finished(...stop)); return null; }
            const [req, listingSnap, profile, quota] = await tx.getAll(
                db.collection("interestRequests").doc(job.requestId),
                db.collection("listings").doc(job.listingId),
                db.collection("users").doc(job.tenantId), quotaRef(db));
            const listing = listingSnap.data(), checkAt = clock();
            if (!safeAccount(account) || profile.get("accountType") !== "Tenant" ||
                !p.eligible(job,req.data(),listing,checkAt) ||
                p.ms(job.contactExpiresAt) <= checkAt + TIMEOUT_MS) {
                tx.update(ref,p.blocked(job,"NO_LONGER_ELIGIBLE")); return null;
            }
            const payload = {sender:SENDER,to:[{email:account.email}],
                ...approvalEmail({firstName:profile.get("personalData.firstName"),listing,deadline:p.ms(job.contactExpiresAt)}),
                // JSON member is case-sensitive: uppercase failed a real deduplication test.
                headers:{idempotencyKey:job.generationId}};
            // HMAC prevents storing a plain address/content fingerprint. Key rotation safely
            // stops a retry whose previous payload can no longer be authenticated.
            const hash = createHmac("sha256",key).update(JSON.stringify(payload)).digest("hex");
            if (job.uncertainSince && (job.payloadHash !== hash ||
                checkAt + TIMEOUT_MS >= p.ms(job.uncertainSince) + p.WINDOW_MS)) {
                tx.update(ref,p.finished("UNCERTAIN","AMBIGUOUS_PAYLOAD_OR_WINDOW")); return null;
            }
            const reservation = p.quotaReservation(quota.get("attemptTimes"),checkAt);
            if (!reservation.allowed) {
                if (reservation.next + TIMEOUT_MS >= p.ms(job.contactExpiresAt) ||
                    (job.uncertainSince && reservation.next + TIMEOUT_MS >= p.ms(job.uncertainSince)+p.WINDOW_MS))
                    tx.update(ref,p.blocked(job,"QUOTA_DEADLINE"));
                else tx.update(ref,{status:"RETRY",lastErrorCode:"LOCAL_QUOTA",nextAttemptAt:stamp(reservation.next),
                    leaseToken:null,leaseUntil:null});
                return null;
            }
            const patch = {status:"PROCESSING",attempts:job.attempts+1,leaseToken:token,
                leaseUntil:stamp(checkAt+p.LEASE_MS),nextAttemptAt:stamp(checkAt+p.LEASE_MS),
                firstAttemptAt:job.firstAttemptAt || stamp(checkAt),
                uncertainSince:job.uncertainSince || stamp(checkAt),payloadHash:hash,
                idempotencyVersion:p.IDEMPOTENCY_VERSION};
            tx.set(quotaRef(db),{attemptTimes:reservation.values});
            tx.update(ref,patch);
            return {job:{...job,...patch,priorUncertainSince:job.uncertainSince},payload,key};
        });
    }
    async function settle(ref, claim, result) {
        return db.runTransaction(async tx => {
            const job = (await tx.get(ref)).data();
            if (!job || job.status !== "PROCESSING" || job.leaseToken !== claim.job.leaseToken) return null;
            const patch = p.outcome(claim.job,result,clock(),stamp);
            tx.update(ref,patch);
            return patch;
        });
    }
    async function process(ref, expected) {
        // At most three POST reservations across all invocations. Only ambiguous
        // results get short in-process retries; explicit 429 waits for recovery.
        for (let n=0;n<p.MAX_ATTEMPTS;n++) {
            const c = await claim(ref,expected);
            if (!c) return;
            // Recheck the live listing and generation after the reservation, immediately
            // before POST. External acceptance cannot be made atomic with Firestore.
            const [request, listing, latest] = await db.getAll(
                db.collection("interestRequests").doc(c.job.requestId),
                db.collection("listings").doc(c.job.listingId),ref);
            const now = clock(), current = latest.data();
            if (!current || current.status !== "PROCESSING" || current.leaseToken !== c.job.leaseToken) return;
            if (!p.eligible(c.job,request.data(),listing.data(),now) ||
                now+TIMEOUT_MS >= p.ms(c.job.contactExpiresAt) ||
                now+TIMEOUT_MS >= p.ms(c.job.uncertainSince)+p.WINDOW_MS ||
                now+TIMEOUT_MS >= p.ms(c.job.leaseUntil)) {
                await db.runTransaction(async tx => {
                    const live = (await tx.get(ref)).data();
                    if (live?.leaseToken === c.job.leaseToken && live.status === "PROCESSING")
                        tx.update(ref,p.blocked({...live,uncertainSince:c.job.priorUncertainSince},"PRE_SEND_INELIGIBLE"));
                });
                return;
            }
            const result = await send(c.payload,c.key);
            const patch = await settle(ref,c,result);
            if (patch) console.info("Interest email result",{status:patch.status,code:patch.lastErrorCode,attempts:c.job.attempts});
            if (!patch || patch.status !== "RETRY" || result.kind !== "ambiguous") return;
            await pause(Math.max(0,p.ms(patch.nextAttemptAt)-clock()));
        }
    }
    return {process};
}
function build({db, options}) {
    return {processInterestEmail:onDocumentWritten({
        document:"emailOutbox/{id}",region:options.region,minInstances:0,maxInstances:1,
        concurrency:1,memory:"256MiB",timeoutSeconds:120,retry:false,
        serviceAccount:"roommatehub-email@roommatehub-74f2f.iam.gserviceaccount.com",
        secrets:[brevoKey]
    },async event => {
        const before = event.data?.before?.data(), after = event.data?.after?.data();
        if (!after || (before && before.dispatchVersion === after.dispatchVersion)) return;
        try { await makeWorker({db}).process(queue(db).doc(event.params.id),after.dispatchVersion); }
        catch { console.error("Interest email processing interrupted; scheduled recovery pending"); }
    })};
}

// Only nonterminal records with due nextAttemptAt are queried. Terminal documents
// use null; exclude null explicitly using a timestamp lower bound.
async function recover(db, now = Date.now(), limit = 50) {
    const docs = (await queue(db).where("nextAttemptAt",">=",stamp(0))
        .where("nextAttemptAt","<=",stamp(now)).orderBy("nextAttemptAt").limit(limit).get()).docs;
    for (const doc of docs) await db.runTransaction(async tx => {
        const job = (await tx.get(doc.ref)).data(), at = Date.now();
        if (!job || !p.due(job,at)) return;
        const stop = p.stopReason(job,at);
        if (stop) { tx.update(doc.ref,p.finished(...stop)); return; }
        const [req, listing] = await tx.getAll(db.collection("interestRequests").doc(job.requestId),
            db.collection("listings").doc(job.listingId));
        if (!p.eligible(job,req.data(),listing.data(),at)) {
            tx.update(doc.ref,p.blocked(job,"NO_LONGER_ELIGIBLE")); return;
        }
        // Bump dispatch only once per sweep. The worker revalidates all state.
        tx.update(doc.ref,{status:"RETRY",leaseToken:null,leaseUntil:null,
            dispatchVersion:job.dispatchVersion+1,nextAttemptAt:stamp(at)});
    });
}
async function cancelForListing(db, listingId, limit = 100) {
    // Best-effort bounded scan; remaining records are rejected by the live
    // eligibility check and hourly recovery. Never delay deletion indefinitely.
    let cursor;
    for (let page=0;page<3;page++) {
        let query = queue(db).where("listingId","==",listingId).orderBy(FieldPath.documentId()).limit(limit);
        if (cursor) query = query.startAfter(cursor);
        const docs = (await query.get()).docs;
        if (!docs.length) break;
        await db.runTransaction(async tx => {
            const current = await tx.getAll(...docs.map(d=>d.ref));
            for (const d of current) {
                const job = d.data();
                if (job?.listingId === listingId && ["PENDING","RETRY"].includes(job.status))
                    tx.update(d.ref,p.blocked(job,"LISTING_DELETED"));
            }
        });
        cursor=docs[docs.length-1];
    }
}
async function purge(db, now = Date.now(), limit = 100) {
    const docs = (await queue(db).where("purgeAt","<=",stamp(now)).orderBy("purgeAt").limit(limit).get()).docs;
    if (!docs.length) return;
    await db.runTransaction(async tx => {
        const current = await tx.getAll(...docs.map(d=>d.ref));
        for (const d of current) {
            const job = d.data();
            if (!job || p.ms(job.purgeAt)>now) continue;
            if (p.TERMINAL.has(job.status)) tx.delete(d.ref);
            else if (p.due(job,now)) tx.update(d.ref,p.finished(...(p.stopReason(job,now)||["CANCELLED","RETENTION_EXPIRED"])));
        }
    });
}
module.exports = {build,makeWorker,recover,cancelForListing,purge};
