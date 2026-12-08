"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const { visible, canDecide, contactAllowed, projectTenant, decisionTimes, ageAt } = require("./workflow-policy");
const now = Date.UTC(2026, 11, 8, 12);
const stamp = n => ({toMillis: () => n});
const listing = {status:"ACTIVE", ownerId:"o"};
const pending = {ownerId:"o",status:"PENDING", generationId:"g",expiresAt:stamp(now+1)};
test("only current pending generation on active owned listing can change", () => {
    assert.ok(canDecide(pending, listing, "g", now));
    assert.ok(!canDecide(pending, listing, "other", now));
    assert.ok(!canDecide(pending, listing, "g", now+1));
    assert.ok(!canDecide(pending, {...listing,status:"DELETING"}, "g", now));
    assert.ok(!canDecide({...pending,status:"APPROVED"}, listing, "g", now));
    assert.ok(!visible(pending, {...listing,ownerId:"other"}, now));
});
test("contact expires at exact server deadline and requires approval", () => {
    const approved = {...pending,status:"APPROVED", expiresAt:stamp(now+100),contactExpiresAt:stamp(now+10)};
    assert.ok(contactAllowed(approved, listing,"g",now+9));
    assert.ok(!contactAllowed(approved, listing,"g",now+10));
    assert.ok(!contactAllowed(pending, listing,"g",now));
    assert.ok(!contactAllowed(approved, null,"g",now));
    assert.equal(decisionTimes(now,true).contactExpiresAt-now,86400000);
    assert.equal(decisionTimes(now,false).expiresAt-now,7*86400000);
});
test("tenant projection excludes private fields", () => {
    const projected = projectTenant({ personalData:{firstName:"A",lastName:"B",birthDate:"09/12/2000",cpf:"secret",rg:"secret",phone:"secret"},
        email:"secret",address:{cep:"secret",city:"C"},preferences:{pets:"Sim"} },now);
    assert.equal(projected.age,25);
    assert.equal(projected.name,"A B");
    assert.equal(projected.pets,"Sim");
    assert.ok(!JSON.stringify(projected).includes("secret"));
    assert.equal(ageAt("31/02/2000",now),null);
});
