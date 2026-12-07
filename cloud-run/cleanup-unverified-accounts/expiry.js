const GRACE_MS = 30 * 60 * 1000;

function isExpired(user, now = Date.now()) {
  const created = Date.parse(user.metadata?.creationTime);
  const providers = user.providerData || [];

  return Boolean(user.email) &&
    user.emailVerified === false &&
    providers.length > 0 &&
    providers.every(provider => provider.providerId === "password") &&
    Number.isFinite(created) &&
    now - created >= GRACE_MS;
}

module.exports = { GRACE_MS, isExpired };
