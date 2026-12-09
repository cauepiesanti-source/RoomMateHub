"use strict";
const ENDPOINT = "https://api.brevo.com/v3/smtp/email";
const TIMEOUT_MS = 10000;
function retryAfter(response) {
    const value = response.headers?.get("retry-after");
    if (value && /^\d+$/.test(value)) return Math.min(Number(value)*1000, 86400000);
    if (value && Number.isFinite(Date.parse(value))) return Math.min(86400000,Math.max(0,Date.parse(value)-Date.now()));
    const reset = response.headers?.get("x-sib-ratelimit-reset");
    return reset && /^\d+$/.test(reset) ? Math.min(Number(reset)*1000,86400000) : 0;
}
async function sendEmail(payload, apiKey, fetchImpl = fetch) {
    // Never emit response bodies, headers, recipient addresses or error messages.
    try {
        const response = await fetchImpl(ENDPOINT, {method:"POST", redirect:"error",
            headers:{"api-key":apiKey,"content-type":"application/json","accept":"application/json"},
            body:JSON.stringify(payload), signal:AbortSignal.timeout(TIMEOUT_MS)});
        let body;
        try { body = await response.json(); } catch { body = null; }
        if (response.status === 201 && typeof body?.messageId === "string" && body.messageId.length <= 512 && body.messageId.trim())
            return {kind:"accepted",messageId:body.messageId};
        if (response.status === 400 && body?.code === "duplicate_parameter")
            return {kind:"duplicate",code:"DUPLICATE_PARAMETER"};
        if (response.status === 429) return {kind:"retry",code:"HTTP_429",retryAfterMs:retryAfter(response)};
        if ([400,401,403,404,402,422].includes(response.status))
            return {kind:"permanent",code:"HTTP_"+response.status};
        return {kind:"ambiguous",code:"HTTP_"+response.status};
    } catch { return {kind:"ambiguous",code:"NETWORK_OR_TIMEOUT"}; }
}
module.exports = {sendEmail, TIMEOUT_MS};

