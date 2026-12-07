const test = require("node:test");
const assert = require("node:assert/strict");
const { GRACE_MS, isExpired } = require("./expiry");

const now = Date.parse("2026-12-07T12:00:00Z");
const user = (age, overrides = {}) => ({
  email: "test@example.com",
  emailVerified: false,
  providerData: [{ providerId: "password" }],
  metadata: { creationTime: new Date(now - age).toISOString() },
  ...overrides
});

test("preserva conta antes de 30 minutos", () => {
  assert.equal(isExpired(user(GRACE_MS - 1), now), false);
});
test("seleciona conta a partir de 30 minutos", () => {
  assert.equal(isExpired(user(GRACE_MS), now), true);
  assert.equal(isExpired(user(GRACE_MS + 1), now), true);
});
test("preserva conta verificada", () => {
  assert.equal(isExpired(user(GRACE_MS, { emailVerified: true }), now), false);
});
test("preserva outros provedores e contas vinculadas", () => {
  assert.equal(isExpired(user(GRACE_MS, { providerData: [{ providerId: "google.com" }] }), now), false);
  assert.equal(isExpired(user(GRACE_MS, { providerData: [{ providerId: "password" }, { providerId: "google.com" }] }), now), false);
});
test("ignora contas sem e-mail, sem provedor ou data válida", () => {
  assert.equal(isExpired(user(GRACE_MS, { email: "" }), now), false);
  assert.equal(isExpired(user(GRACE_MS, { providerData: [] }), now), false);
  assert.equal(isExpired(user(GRACE_MS, { metadata: { creationTime: "invalid" } }), now), false);
});
