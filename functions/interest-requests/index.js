"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getFirestore, Timestamp } = require("firebase-admin/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { randomUUID } = require("node:crypto");
const { PENDING_MS, CONSENT_VERSION, validListingId, pairId, stateAt } = require("./policy");

initializeApp();
const db = getFirestore();
const requests = db.collection("interestRequests");
const rejections = db.collection("interestRejections");
const options = { region: "us-central1", minInstances: 0, maxInstances: 3, memory: "256MiB",
    serviceAccount: "roommatehub-interests@roommatehub-74f2f.iam.gserviceaccount.com", invoker: "public" };

function verifiedUid(call) {
    if (!call.auth) throw new HttpsError("unauthenticated", "Autenticação necessária.");
    if (call.auth.token.email_verified !== true) {
        throw new HttpsError("permission-denied", "Verifique seu e-mail.");
    }
    return call.auth.uid;
}

function requireTenant(profile) {
    if (!profile.exists || profile.get("accountType") !== "Tenant" ||
        !profile.get("personalData.firstName") || !profile.get("personalData.lastName")) {
        throw new HttpsError("permission-denied", "Perfil Tenant necessário.");
    }
}

function assertPair(snapshot, uid, listingId) {
    if (snapshot.exists && (snapshot.get("tenantId") !== uid ||
        snapshot.get("listingId") !== listingId)) {
        throw new HttpsError("internal", "Registro inconsistente.");
    }
}

exports.manifestInterest = onCall(options, async (call) => {
    const uid = verifiedUid(call);
    const { listingId, consentVersion } = call.data || {};
    if (!validListingId(listingId) || consentVersion !== CONSENT_VERSION) {
        throw new HttpsError("invalid-argument", "Anúncio ou consentimento inválido.");
    }

    const key = pairId(uid, listingId);
    const requestRef = requests.doc(key);
    const rejectionRef = rejections.doc(key);
    const generationId = randomUUID();

    return db.runTransaction(async (tx) => {
        const [profile, listing, previous, rejected] = await tx.getAll(
            db.collection("users").doc(uid),
            db.collection("listings").doc(listingId),
            requestRef,
            rejectionRef
        );
        requireTenant(profile);
        if (!listing.exists || listing.get("status") !== "ACTIVE" ||
            typeof listing.get("ownerId") !== "string" || listing.get("ownerId") === uid) {
            throw new HttpsError("failed-precondition", "Anúncio indisponível.");
        }
        assertPair(previous, uid, listingId);
        assertPair(rejected, uid, listingId);
        const nowMs = Date.now();
        const state = stateAt(previous.data(), rejected.exists, nowMs);
        if (state !== "AVAILABLE") return { listingId, state };

        tx.set(requestRef, {
            tenantId: uid,
            ownerId: listing.get("ownerId"),
            listingId,
            generationId,
            consentVersion: CONSENT_VERSION,
            status: "PENDING",
            createdAt: Timestamp.fromMillis(nowMs),
            expiresAt: Timestamp.fromMillis(nowMs + PENDING_MS)
        });
        return { listingId, state: "PENDING" };
    });
});

exports.getInterestStates = onCall(options, async (call) => {
    const uid = verifiedUid(call);
    const ids = call.data?.listingIds;
    if (!Array.isArray(ids) || ids.length < 1 || ids.length > 50 ||
        ids.some(id => !validListingId(id)) || new Set(ids).size !== ids.length) {
        throw new HttpsError("invalid-argument", "Informe de 1 a 50 anúncios distintos.");
    }
    requireTenant(await db.collection("users").doc(uid).get());
    const refs = ids.flatMap(id => {
        const key = pairId(uid, id);
        return [requests.doc(key), rejections.doc(key)];
    });
    const snapshots = await db.getAll(...refs);
    const nowMs = Date.now();
    return { states: ids.map((listingId, i) => {
        const request = snapshots[i * 2];
        const rejected = snapshots[i * 2 + 1];
        assertPair(request, uid, listingId);
        assertPair(rejected, uid, listingId);
        return { listingId, state: stateAt(request.data(), rejected.exists, nowMs) };
    }) };
});

Object.assign(exports, require("./workflow").build({ db, options, verifiedUid, requireTenant, assertPair }));

Object.assign(exports, require("./cleanup").build({ db, options, verifiedUid }));
Object.assign(exports, require("./email-outbox").build({ db, options }));
