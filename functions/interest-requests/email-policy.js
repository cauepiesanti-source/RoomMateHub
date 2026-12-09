"use strict";
const { createHash } = require("node:crypto");
const { DAY_MS } = require("./policy");
const { contactAllowed } = require("./workflow-policy");

const MAX_ATTEMPTS = 3, QUOTA = 280, LEASE_MS = 120000, WINDOW_MS = 600000;
const RETENTION_MS = 14 * DAY_MS;
const TERMINAL = new Set(["ACCEPTED", "FAILED", "UNCERTAIN", "CANCELLED"]);
const ms = value => value?.toMillis?.() ?? null;
const outboxId = (requestId, generationId) => createHash("sha256")
    .update(JSON.stringify(["INTEREST_APPROVED", requestId, generationId])).digest("hex");
function newNotification(requestId, r, times, stamp) {
    return {
        type: "INTEREST_APPROVED", requestId, generationId: r.generationId,
        tenantId: r.tenantId, listingId: r.listingId, status: "PENDING",
        attempts: 0, dispatchVersion: 1, createdAt: stamp(times.decidedAt),
        contactExpiresAt: stamp(times.contactExpiresAt), nextAttemptAt: stamp(times.decidedAt),
        leaseUntil: null, leaseToken: null, firstAttemptAt: null,
        uncertainSince: null, payloadHash: null, providerMessageId: null, lastErrorCode: null,
        purgeAt: stamp(times.decidedAt + RETENTION_MS)
    };
}
function eligible(job, request, listing, now) {
    return job.type === "INTEREST_APPROVED" && !!request &&
        job.tenantId === request.tenantId && job.listingId === request.listingId &&
        ms(job.contactExpiresAt) === ms(request.contactExpiresAt) &&
        ms(job.contactExpiresAt) > now && !!contactAllowed(request, listing, job.generationId, now);
}
function stopReason(job, now) {
    if (TERMINAL.has(job.status)) return null;
    const uncertain = ms(job.uncertainSince);
    if (uncertain !== null && (now >= uncertain + WINDOW_MS || job.attempts >= MAX_ATTEMPTS))
        return ["UNCERTAIN", "AMBIGUOUS_LIMIT"];
    if (!(ms(job.contactExpiresAt) > now))
        return [uncertain !== null ? "UNCERTAIN" : "CANCELLED", "CONTACT_EXPIRED"];
    if (job.attempts >= MAX_ATTEMPTS) return ["FAILED", "ATTEMPT_LIMIT"];
    return null;
}
function due(job, now) {
    return !TERMINAL.has(job.status) && ["PENDING","RETRY","PROCESSING"].includes(job.status) &&
        ms(job.nextAttemptAt) !== null && ms(job.nextAttemptAt) <= now &&
        (job.status !== "PROCESSING" || ms(job.leaseUntil) <= now);
}
function quotaReservation(values, now) {
    // Count every reserved HTTP attempt, even when its response is lost.
    const active = (Array.isArray(values) ? values : []).filter(t => Number.isSafeInteger(t) && t > now - DAY_MS).sort((a,b) => a-b);
    return active.length >= QUOTA
        ? { allowed: false, next: active[0] + DAY_MS }
        : { allowed: true, values: [...active, now] };
}
function finished(status, code, extra = {}) {
    return {status, lastErrorCode: code, nextAttemptAt: null, leaseUntil: null, leaseToken: null, payloadHash: null, ...extra};
}
function blocked(job, code) {
    return finished(ms(job.uncertainSince) !== null ? "UNCERTAIN" : "CANCELLED", code);
}
function outcome(job, result, now, stamp) {
    // uncertainSince was set BEFORE the POST. Keep it if a prior POST could
    // have been accepted, even when a subsequent request fails definitively.
    const prior = job.priorUncertainSince;
    const ambiguous = result.kind === "ambiguous" ? job.uncertainSince : prior;
    if (result.kind === "accepted" || (result.kind === "duplicate" && prior != null))
        return finished("ACCEPTED", result.kind === "duplicate" ? "IDEMPOTENT_DUPLICATE" : null,
            {providerMessageId: result.messageId || null, acceptedAt: stamp(now), uncertainSince: null, payloadHash: null});
    if (result.kind === "duplicate") return finished("UNCERTAIN", "UNEXPECTED_DUPLICATE");
    const uncertain = ms(ambiguous) !== null;
    if (result.kind === "permanent" || job.attempts >= MAX_ATTEMPTS)
        return finished(uncertain ? "UNCERTAIN" : "FAILED", result.code, {uncertainSince: ambiguous});
    const wait = result.kind === "ambiguous" ? (job.attempts === 1 ? 2000 : 5000)
        : Math.max(job.attempts === 1 ? 60000 : 300000, result.retryAfterMs || 0);
    const next = now + wait;
    if (next >= ms(job.contactExpiresAt) || (uncertain && next >= ms(ambiguous) + WINDOW_MS))
        return finished(uncertain ? "UNCERTAIN" : "CANCELLED", result.code, {uncertainSince: ambiguous});
    return {status:"RETRY", lastErrorCode:result.code, nextAttemptAt:stamp(next), leaseUntil:null,
        leaseToken:null, uncertainSince:ambiguous, payloadHash:uncertain ? job.payloadHash : null};
}
module.exports = {MAX_ATTEMPTS, QUOTA, LEASE_MS, WINDOW_MS, RETENTION_MS, TERMINAL, ms,
    outboxId, newNotification, eligible, stopReason, due, quotaReservation, finished, blocked, outcome};

