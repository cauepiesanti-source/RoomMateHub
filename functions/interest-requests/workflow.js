"use strict";
const { Timestamp, FieldPath } = require("firebase-admin/firestore");
const { getAuth } = require("firebase-admin/auth");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { pairId, validListingId } = require("./policy");
const { historyRecord, canDecide, contactAllowed, projectTenant, decisionTimes } = require("./workflow-policy");

const { outboxId, newNotification } = require("./email-policy");

const PAGE = 50;
const validKey = key => typeof key === "string" && /^[a-f0-9]{64}$/.test(key);
const validGeneration = gen => typeof gen === "string" && /^[a-f0-9-]{36}$/.test(gen);
const fail = () => { throw new HttpsError("failed-precondition", "Solicitação indisponível ou alterada."); };
function role(profile, expected) {
    if (!profile.exists || profile.get("accountType") !== expected)
        throw new HttpsError("permission-denied", "Perfil não autorizado.");
}
function params(call) {
    const { requestId, generationId } = call.data || {};
    if (!validKey(requestId) || !validGeneration(generationId))
        throw new HttpsError("invalid-argument", "Solicitação inválida.");
    return { requestId, generationId };
}
function summary(listing) {
    return { title: listing.buildingName || ("Imóvel em " + (listing.address?.neighborhood || "")),
        locality: [listing.address?.neighborhood, listing.address?.city, listing.address?.state].filter(Boolean).join(" · ") };
}

function build({db, options, verifiedUid, requireTenant}) {
    const requests = db.collection("interestRequests"), users = db.collection("users"),
        listings = db.collection("listings"), rejections = db.collection("interestRejections");

    async function page(call, isOwner) {
        const uid = verifiedUid(call);
        const profile = await users.doc(uid).get();
        if (isOwner) role(profile, "Owner"); else requireTenant(profile);
        const now = Date.now();
        let query = requests.where(isOwner ? "ownerId" : "tenantId", "==", uid)
            .where("expiresAt", ">", Timestamp.fromMillis(now))
            .orderBy("expiresAt").orderBy(FieldPath.documentId()).limit(PAGE);
        const cursor = call.data?.cursor;
        if (cursor != null) {
            if (!validKey(cursor.id) || !Number.isSafeInteger(cursor.expiresAt) ||
                cursor.expiresAt < 0 || cursor.expiresAt > 8640000000000000)
                throw new HttpsError("invalid-argument", "Cursor inválido.");
            query = query.startAfter(Timestamp.fromMillis(cursor.expiresAt), cursor.id);
        }
        const docs = (await query.get()).docs;
        const ids = [...new Set(docs.map(d => d.get("listingId")))].filter(validListingId);
        const listingDocs = ids.length ? await db.getAll(...ids.map(id => listings.doc(id))) : [];
        const byId = new Map(listingDocs.map(d => [d.id, d.data()]));
        const rows = docs.filter(d => historyRecord(d.data(), byId.get(d.get("listingId")), Date.now()));
        // Owner only receives the fields agreed at consent, never full users docs.
        const tenantIds = isOwner ? [...new Set(rows.map(d => d.get("tenantId")))] : [];
        const profiles = tenantIds.length ? await db.getAll(...tenantIds.map(id => users.doc(id))) : [];
        const byTenant = new Map(profiles.map(d => [d.id, d]));
        const result = rows.filter(d => !isOwner || byTenant.get(d.get("tenantId"))?.get("accountType") === "Tenant")
            .filter(d => historyRecord(d.data(), byId.get(d.get("listingId")), Date.now()))
            .map(d => {
                const listing = byId.get(d.get("listingId"));
                const r = historyRecord(d.data(), listing, now);
                return { requestId: d.id, generationId: r.generationId, listingId: r.listingId,
                    ...(r.listingDeleted ? {title:r.listingTitle, locality:r.listingLocality} : summary(listing)),
                    listingDeleted: r.listingDeleted === true, closedAt: r.closedAt?.toMillis() ?? null, status: r.status, createdAt: r.createdAt.toMillis(),
                    decidedAt: r.decidedAt?.toMillis() ?? null, expiresAt: r.expiresAt.toMillis(),
                    contactExpiresAt: r.contactExpiresAt?.toMillis() ?? null,
                    ...(isOwner ? { tenant: projectTenant(byTenant.get(r.tenantId).data(), Date.now()) } : {}) };
            });
        const last = docs[docs.length - 1];
        return { rows: result, serverNow: Date.now(),
            next: docs.length === PAGE ? { id: last.id, expiresAt: last.get("expiresAt").toMillis() } : null };
    }

    async function mutate(call, isOwner) {
        const uid = verifiedUid(call);
        const {requestId, generationId} = params(call);
        const decision = call.data?.decision;
        if (isOwner && !["APPROVED", "REJECTED"].includes(decision))
            throw new HttpsError("invalid-argument", "Decisão inválida.");
        return db.runTransaction(async tx => {
            const ref = requests.doc(requestId);
            const [profile, snap] = await tx.getAll(users.doc(uid), ref);
            if (isOwner) role(profile, "Owner"); else requireTenant(profile);
            if (!snap.exists || snap.get(isOwner ? "ownerId" : "tenantId") !== uid)
                throw new HttpsError("permission-denied", "Solicitação não autorizada.");
            const r = snap.data();
            const listing = (await tx.get(listings.doc(r.listingId))).data();
            const now = Date.now();
            if (!canDecide(r, listing, generationId, now)) fail();
            if (!isOwner) {
                tx.delete(ref);
            } else {
                const times = decisionTimes(now, decision === "APPROVED");
                tx.update(ref, {
                    status: decision, decidedAt: Timestamp.fromMillis(times.decidedAt),
                    expiresAt: Timestamp.fromMillis(times.expiresAt),
                    contactExpiresAt: times.contactExpiresAt == null ? null : Timestamp.fromMillis(times.contactExpiresAt)
                });
                if (decision === "APPROVED") {
                    tx.create(db.collection("emailOutbox").doc(outboxId(requestId, generationId)),
                        newNotification(requestId, r, times, Timestamp.fromMillis));
                }
                if (decision === "REJECTED") {
                    tx.set(rejections.doc(pairId(r.tenantId, r.listingId)), {
                        tenantId: r.tenantId, listingId: r.listingId
                    });
                }
            }
            return { ok: true };
        });
    }

    async function contact(call) {
        const uid = verifiedUid(call);
        const { requestId, generationId } = params(call);
        return db.runTransaction(async tx => {
            const [profile, snap] = await tx.getAll(users.doc(uid), requests.doc(requestId));
            requireTenant(profile);
            if (!snap.exists || snap.get("tenantId") !== uid)
                throw new HttpsError("permission-denied", "Solicitação não autorizada.");
            const r = snap.data();
            const [listing, owner] = await tx.getAll(listings.doc(r.listingId), users.doc(r.ownerId));
            role(owner, "Owner");
            if (!contactAllowed(r, listing.data(), generationId, Date.now())) fail();
            const method = owner.get("personalData.contactMethod");
            let value;
            if (method === "Email") {
                // Use the current authenticated email, not a stale profile copy.
                const account = await getAuth().getUser(r.ownerId);
                value = account.email;
            } else if (method === "WhatsApp" || method === "Telefone") {
                value = owner.get("personalData.phone");
            }
            const now = Date.now();
            if (!contactAllowed(r, listing.data(), generationId, now)) fail();
            if (typeof value !== "string" || !value.trim() || value.length > 200)
                throw new HttpsError("failed-precondition", "Contato indisponível.");
            return { method, value, remainingMs: r.contactExpiresAt.toMillis() - now };
        }, {readOnly:true});
    }

    return {
        listTenantInterests: onCall(options, call => page(call, false)),
        listOwnerInterests: onCall(options, call => page(call, true)),
        cancelInterest: onCall(options, call => mutate(call, false)),
        decideInterest: onCall(options, call => mutate(call, true)),
        getOwnerContact: onCall(options, contact)
    };
}
module.exports = { build };
