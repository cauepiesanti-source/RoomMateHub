"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { DAY_MS, PENDING_MS, HISTORY_MS, CONTACT_MS, pairId, stateAt, validListingId } = require("./policy");
const now = 1000000000;
const request = (status, expiry) => ({ status, expiresAt: { toMillis: () => expiry } });

test("seven-day deadlines and 24-hour contact duration", () => {
    assert.equal(PENDING_MS, 7 * DAY_MS);
    assert.equal(HISTORY_MS, 7 * DAY_MS);
    assert.equal(CONTACT_MS, DAY_MS);
});
test("pending and approved block repeats until the exact deadline", () => {
    for (const status of ["PENDING", "APPROVED"]) {
        assert.equal(stateAt(request(status, now + 1), false, now), status);
        assert.equal(stateAt(request(status, now), false, now), "AVAILABLE");
    }
});
test("rejection never permits another request even after history expiry", () => {
    assert.equal(stateAt(request("REJECTED", now + 1), true, now), "REJECTED");
    assert.equal(stateAt(request("REJECTED", now), true, now), "REJECTED_BLOCKED");
    assert.equal(stateAt(undefined, true, now), "REJECTED_BLOCKED");
    assert.equal(stateAt(request("REJECTED", now), false, now), "REJECTED_BLOCKED");
});
test("pair identity is deterministic and distinct", () => {
    assert.equal(pairId("a", "b"), pairId("a", "b"));
    assert.notEqual(pairId("a", "b"), pairId("b", "a"));
    assert.notEqual(pairId("a:b", "c"), pairId("a", "b:c"));
    assert.equal(stateAt(undefined, false, now), "AVAILABLE");
});
test("malformed stored state fails closed and input is bounded", () => {
    assert.throws(() => stateAt({ status: "UNKNOWN" }, false, now));
    assert.equal(validListingId("valid_123"), true);
    assert.equal(validListingId("../bad"), false);
    assert.equal(validListingId("a".repeat(129)), false);
});
