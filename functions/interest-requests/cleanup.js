"use strict";
const { Timestamp } = require("firebase-admin/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { validListingId } = require("./policy");

const { archiveFields } = require("./workflow-policy");
const { FieldPath } = require("firebase-admin/firestore");
const { recover, cancelForListing, purge } = require("./email-outbox");
const BATCH = 100;

function build({db, options, verifiedUid}) {
    const requests = db.collection("interestRequests");
    const rejections = db.collection("interestRejections");
    const listings = db.collection("listings");
    const users = db.collection("users");

    // Marking DELETING is a prerequisite. New interests, decisions and contacts
    // already refuse that state. All deletions are safe to retry.
    async function archive(listingId, ownerId, removeMarkers = false) {
        for (const collection of removeMarkers ? [requests, rejections] : [requests]) {
            let cursor;
            while (true) {
                let query = collection.where("listingId", "==", listingId).orderBy(FieldPath.documentId()).limit(BATCH);
                if (cursor) query = query.startAfter(cursor);
                const docs = (await query.get()).docs;
                if (!docs.length) break;
                await db.runTransaction(async tx => {
                    const listing = await tx.get(listings.doc(listingId));
                    if (!listing.exists || listing.get("ownerId") !== ownerId ||
                        listing.get("status") !== "DELETING")
                        throw new HttpsError("failed-precondition", "Exclusão não autorizada.");
                    const current = await tx.getAll(...docs.map(d => d.ref));
                    for (const [i, doc] of current.entries()) {
                        if (!doc.exists || doc.get("listingId") !== listingId) continue;
                        if (collection === rejections) { tx.delete(doc.ref); continue; }
                        if (doc.get("generationId") !== docs[i].get("generationId"))
                            throw new Error("Geração alterada durante encerramento.");
                        const patch = archiveFields(doc.data(), listing.data());
                        if (patch) tx.update(doc.ref, patch);
                    }
                });
                cursor = docs[docs.length - 1].id;
            }
        }
    }

    const finalize = onCall({...options, timeoutSeconds: 120}, async call => {
        const uid = verifiedUid(call);
        const listingId = call.data?.listingId;
        if (!validListingId(listingId)) throw new HttpsError("invalid-argument", "Anúncio inválido.");
        const profile = await users.doc(uid).get();
        if (!profile.exists || profile.get("accountType") !== "Owner")
            throw new HttpsError("permission-denied", "Perfil Owner necessário.");
        const listing = await listings.doc(listingId).get();
        if (!listing.exists) return {ok:true}; // retry after committed deletion
        if (listing.get("ownerId") !== uid)
            throw new HttpsError("permission-denied", "Anúncio de outro proprietário.");
        if (listing.get("status") !== "DELETING")
            throw new HttpsError("failed-precondition", "Anúncio não está em exclusão.");
        try {
            await archive(listingId, uid, true);
            // Email housekeeping must never block the existing deletion flow.
            try { await cancelForListing(db, listingId); }
            catch { console.warn("Falha ao cancelar notificações; recuperação agendada"); }
        } catch (e) {
            // Two devices may finalize concurrently; absent means already done.
            if (!(await listings.doc(listingId).get()).exists) return {ok:true};
            throw e;
        }
        await db.runTransaction(async tx => {
            const current = await tx.get(listings.doc(listingId));
            if (!current.exists) return;
            if (current.get("ownerId") !== uid || current.get("status") !== "DELETING")
                throw new HttpsError("failed-precondition", "Anúncio alterado.");
            tx.delete(current.ref);
        });
        return {ok:true};
    });

    // Scheduler invokes a private function using IAM. No client endpoint.
    // At most 500 expired records per run; revalidate inside a transaction
    // so a renewed generation can never be deleted using a stale query result.
    const sweep = onSchedule({
        schedule: "every 60 minutes", timeZone: "America/Sao_Paulo",
        region: options.region, memory: "256MiB", minInstances: 0, maxInstances: 1,
        serviceAccount: "roommatehub-interest-cleanup@roommatehub-74f2f.iam.gserviceaccount.com", timeoutSeconds: 120, retryCount: 0
    }, async () => {
        const cutoff = Date.now();
        let removed = 0;
        for (let page = 0; page < 5; page++) {
            const docs = (await requests.where("expiresAt", "<=", Timestamp.fromMillis(cutoff))
                .orderBy("expiresAt").limit(BATCH).get()).docs;
            if (!docs.length) break;
            removed += await db.runTransaction(async tx => {
                const current = await tx.getAll(...docs.map(d => d.ref));
                const ids = [...new Set(current.filter(d => d.exists && !d.get("listingDeleted") &&
                    d.get("status") === "PENDING").map(d => d.get("listingId")))];
                const sources = ids.length ? await tx.getAll(...ids.map(id => listings.doc(id))) : [];
                const byListing = new Map(sources.map(d => [d.id, d.data()]));
                let count = 0;
                for (let i = 0; i < current.length; i++) {
                    const d = current[i];
                    if (d.exists && d.get("generationId") === docs[i].get("generationId") &&
                        d.get("expiresAt")?.toMillis() <= cutoff) {
                        const patch = archiveFields(d.data(), byListing.get(d.get("listingId")));
                        if (patch && patch.expiresAt.toMillis() > cutoff) tx.update(d.ref, patch);
                        else { tx.delete(d.ref); count++; }
                    }
                }
                return count;
            });
        }
        // Resume archiving interests of abandoned DELETING listings, but never
        // delete the listing here: photo removal is still the Owner's workflow.
        // Only a bounded number per execution; no scan of all ACTIVE listings.
        const deleting = (await listings.where("status", "==", "DELETING").limit(20).get()).docs;
        let failures = 0;
        for (const listing of deleting) {
            try { await archive(listing.id, listing.get("ownerId")); }
            catch (e) { failures++; console.warn("Falha na limpeza de solicitações", e.code || e.name); }
        }
        // Recover independently; no Brevo credentials or outbound HTTP here.
        try { await recover(db); } catch { failures++; console.warn("Falha na recuperação de notificações"); }
        try { await purge(db); } catch { failures++; console.warn("Falha na limpeza de notificações"); }
        console.info("Limpeza de solicitações", { removed, deletingListings: deleting.length, failures });
        if (failures) throw new Error("Limpeza parcial; nova tentativa na próxima execução.");
    });
    return { finalizeListingDeletion: finalize, cleanupExpiredInterests: sweep };
}
module.exports = {build};
