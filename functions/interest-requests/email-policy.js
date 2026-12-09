"use strict";
const { createHash } = require("node:crypto");
const { DAY_MS } = require("./policy");
const { contactAllowed } = require("./workflow-policy");

const MAX_ATTEMPTS = 3, QUOTA = 280, LEASE_MS = 120000, WINDOW_MS = 600000;
const RETENTION_MS = 14 * DAY_MS;
// v2 identifies the empirically validated lowercase Brevo JSON property.
const IDEMPOTENCY_VERSION = 2;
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
        uncertainSince: null, payloadHash: null, idempotencyVersion: null,
        providerMessageId: null, lastErrorCode: null,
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
    // Never replay a potentially accepted POST from an older/unknown payload format.
    if (uncertain !== null && (job.idempotencyVersion !== IDEMPOTENCY_VERSION ||
        typeof job.payloadHash !== "string" || !job.payloadHash))
        return ["UNCERTAIN", "UNVERIFIED_IDEMPOTENCY"];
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
    // uncertainSince is reserved before POST. A definite rejection clears only
    // the current attempt's uncertainty, never that of an earlier ambiguous POST.
    const prior = job.priorUncertainSince ?? null;
    const ambiguous = result.kind === "ambiguous" ? job.uncertainSince : prior;
    const uncertain = ms(ambiguous) !== null;
    if (result.kind === "accepted")
        return finished("ACCEPTED", null,
            {providerMessageId: result.messageId || null, acceptedAt: stamp(now), uncertainSince: null});
    // The worker has checked the exact payload HMAC and the time window before POST.
    // A duplicate on the first attempt is unexpected and is not proof of acceptance.
    if (result.kind === "duplicate") {
        if (prior != null && job.idempotencyVersion === IDEMPOTENCY_VERSION &&
            typeof job.payloadHash === "string" && job.payloadHash &&
            now < ms(prior) + WINDOW_MS)
            return finished("ACCEPTED", "IDEMPOTENT_DUPLICATE",
                {providerMessageId:null, acceptedAt:stamp(now), uncertainSince:null});
        return finished("UNCERTAIN", "UNEXPECTED_DUPLICATE");
    }
    if (!["retry","ambiguous"].includes(result.kind) || job.attempts >= MAX_ATTEMPTS)
        return finished(uncertain ? "UNCERTAIN" : "FAILED", result.code, {uncertainSince:ambiguous});
    const wait = result.kind === "ambiguous" ? (job.attempts === 1 ? 2000 : 5000)
        : Math.max(job.attempts === 1 ? 60000 : 300000, result.retryAfterMs || 0);
    const next = now + wait;
    if (next >= ms(job.contactExpiresAt) || (uncertain && next >= ms(ambiguous) + WINDOW_MS))
        return finished(uncertain ? "UNCERTAIN" : "CANCELLED", result.code, {uncertainSince:ambiguous});
    return {status:"RETRY",lastErrorCode:result.code,nextAttemptAt:stamp(next),
        leaseUntil:null,leaseToken:null,uncertainSince:ambiguous,payloadHash:uncertain ? job.payloadHash : null};
}
module.exports = {MAX_ATTEMPTS, QUOTA, LEASE_MS, WINDOW_MS, RETENTION_MS, IDEMPOTENCY_VERSION, TERMINAL, ms,
    outboxId, newNotification, eligible, stopReason, due, quotaReservation, finished, blocked, outcome};
