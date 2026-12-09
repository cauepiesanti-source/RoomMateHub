"use strict";
const { HISTORY_MS, CONTACT_MS } = require("./policy");

// updatedAt is the immutable server timestamp of the DELETING transition.
function archiveFields(r, listing) {
    const at = listing?.updatedAt;
    if (listing?.status !== "DELETING" || r.ownerId !== listing.ownerId ||
        r.listingDeleted || !at || !(r.expiresAt?.toMillis() > at.toMillis()) ||
        !["PENDING", "APPROVED", "REJECTED"].includes(r.status)) return null;
    const patch = {
        listingDeleted: true, listingDeletedAt: at, contactExpiresAt: null,
        listingTitle: listing.buildingName || ("Imóvel em " + (listing.address?.neighborhood || "")),
        listingLocality: [listing.address?.neighborhood, listing.address?.city, listing.address?.state].filter(Boolean).join(" · ")
    };
    if (r.status === "PENDING") {
        const { Timestamp } = require("firebase-admin/firestore");
        Object.assign(patch, {status: "CLOSED", closedAt: at,
            expiresAt: Timestamp.fromMillis(at.toMillis() + HISTORY_MS)});
    }
    return patch;
}
function historyRecord(r, listing, now) {
    const patch = archiveFields(r, listing);
    const current = patch ? {...r, ...patch} : r;
    if (current.listingDeleted) return current.expiresAt.toMillis() > now ? current : null;
    return visible(current, listing, now) ? current : null;
}
function visible(record, listing, now) {
    return !!record && !record.listingDeleted && !!listing && listing.status === "ACTIVE" &&
        listing.ownerId === record.ownerId &&
        ["PENDING", "APPROVED", "REJECTED"].includes(record.status) &&
        record.expiresAt?.toMillis() > now;
}
function canDecide(record, listing, generation, now) {
    return visible(record, listing, now) && record.status === "PENDING" &&
        record.generationId === generation;
}
function contactAllowed(record, listing, generation, now) {
    return visible(record, listing, now) && record.status === "APPROVED" &&
        record.generationId === generation && record.contactExpiresAt?.toMillis() > now;
}
function ageAt(birthDate, now) {
    const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(birthDate || "");
    if (!match) return null;
    const [, dd, mm, yyyy] = match;
    const d = Number(dd), m = Number(mm), y = Number(yyyy);
    const birthday = new Date(Date.UTC(y, m - 1, d));
    if (birthday.getUTCFullYear() !== y || birthday.getUTCMonth() !== m - 1 ||
        birthday.getUTCDate() !== d) return null;
    const parts = new Intl.DateTimeFormat("en-GB", {timeZone:"America/Sao_Paulo",
        year:"numeric", month:"numeric", day:"numeric"}).formatToParts(new Date(now));
    const part = type => Number(parts.find(p => p.type === type).value);
    const age = part("year") - y - (part("month") < m || (part("month") === m && part("day") < d) ? 1 : 0);
    return age >= 0 && age <= 120 ? age : null;
}
function projectTenant(profile, now) {
    const p = profile.personalData || {}, a = profile.address || {}, prefs = profile.preferences || {};
    const str = value => typeof value === "string" ? value.slice(0, 4000) : "";
    return {
        name: [str(p.firstName), str(p.lastName)].filter(Boolean).join(" "),
        age: ageAt(p.birthDate, now),
        profession: str(p.profession), education: str(p.education),
        city: str(a.city), state: str(a.state), description: str(profile.description),
        pets: str(prefs.pets), smoker: str(prefs.smoker), hasVehicle: str(prefs.hasVehicle),
        nationality: str(p.nationality), sex: str(prefs.sex),
        civilStatus: str(prefs.civilStatus), children: str(prefs.children)
    };
}
function decisionTimes(now, approved) {
    return { decidedAt: now, expiresAt: now + HISTORY_MS,
        contactExpiresAt: approved ? now + CONTACT_MS : null };
}
module.exports = { archiveFields, historyRecord, visible, canDecide, contactAllowed, projectTenant, ageAt, decisionTimes };
