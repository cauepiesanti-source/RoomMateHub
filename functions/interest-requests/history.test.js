"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const { Timestamp } = require("firebase-admin/firestore");
const { archiveFields, historyRecord, contactAllowed } = require("./workflow-policy");
const { HISTORY_MS } = require("./policy");
const at = Timestamp.fromMillis(1000);
const listing = {status:"DELETING", ownerId:"o", updatedAt:at, buildingName:"Casa", address:{city:"SP", street:"PRIVATE"}};
for (const status of ["PENDING","APPROVED","REJECTED"]) {
    test("archive " + status + " once, preserving original generation and deadline", () => {
        const r = {ownerId:"o",generationId:"g",status,expiresAt:Timestamp.fromMillis(2000)};
        const patch = archiveFields(r,listing);
        const archived = {...r,...patch};
        assert.equal(archived.expiresAt.toMillis(),status === "PENDING" ? 1000 + HISTORY_MS : 2000);
        assert.equal(archived.status,status === "PENDING" ? "CLOSED" : status);
        assert.equal(archiveFields(archived,listing),null);
        assert.equal(archiveFields({...r,expiresAt:at},listing),null);
        assert.deepEqual(historyRecord(r,listing,1500),historyRecord(archived,undefined,1500));
        assert.equal(historyRecord(archived,undefined,archived.expiresAt.toMillis()),null);
        assert.equal(contactAllowed(archived,{status:"ACTIVE",ownerId:"o"},"g",1500),false);
        assert(!JSON.stringify(patch).includes("PRIVATE"));
    });
}
