"use strict";

const { createHash } = require("node:crypto");
const DAY_MS = 24 * 60 * 60 * 1000;
const HISTORY_MS = 7 * DAY_MS;
const PENDING_MS = 7 * DAY_MS;
const CONTACT_MS = DAY_MS;
const CONSENT_VERSION = 1;

function validListingId(id) {
    return typeof id === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(id);
}

function pairId(tenantId, listingId) {
    return createHash("sha256").update(JSON.stringify([tenantId, listingId])).digest("hex");
}

/** Server time only. A rejection marker survives the visible history. */
function stateAt(request, rejected, nowMs) {
    if (request) {
        const { status, expiresAt } = request;
        if (status === "CLOSED" && request.listingDeleted) return nowMs < expiresAt.toMillis() ? "CLOSED" : "AVAILABLE";
        if (!["PENDING", "APPROVED", "REJECTED"].includes(status) ||
            !expiresAt || typeof expiresAt.toMillis !== "function") {
            throw new Error("Invalid request state");
        }
        const expiresMs = expiresAt.toMillis();
        if (!Number.isFinite(expiresMs)) throw new Error("Invalid expiry");
        if (status === "REJECTED") {
            return nowMs < expiresMs ? "REJECTED" : "REJECTED_BLOCKED";
        }
        if (!rejected && nowMs < expiresMs) return status;
    }
    return rejected ? "REJECTED_BLOCKED" : "AVAILABLE";
}

module.exports = { DAY_MS, HISTORY_MS, PENDING_MS, CONTACT_MS, CONSENT_VERSION, validListingId, pairId, stateAt };
