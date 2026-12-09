"use strict";
const test=require("node:test"),assert=require("node:assert/strict");
const {sendEmail}=require("./brevo");
const mock=(status,body,headers={})=>async()=>({status,json:async()=>body,headers:{get:k=>headers[k]}});
test("201 means accepted, not delivered; headers and payload",async()=>{
    const payload={headers:{IdempotencyKey:"g"}};
    const result=await sendEmail(payload,"fake",async(url,opts)=>{
        assert.equal(url,"https://api.brevo.com/v3/smtp/email");assert.equal(opts.headers["api-key"],"fake");
        assert.equal(opts.method,"POST");assert.equal(opts.redirect,"error");assert.deepEqual(JSON.parse(opts.body),payload);
        return {status:201,json:async()=>({messageId:"id"})};
    });
    assert.deepEqual(result,{kind:"accepted",messageId:"id"});
});
test("classifies duplicate, 429, invalid key, timeout, malformed success and 5xx",async()=>{
    for(const [status,body,kind] of [[400,{code:"duplicate_parameter"},"duplicate"],[429,{},"retry"],
        [401,{},"permanent"],[400,{},"permanent"],[201,{},"ambiguous"],[503,{},"ambiguous"]])
        assert.equal((await sendEmail({},"fake",mock(status,body))).kind,kind);
    assert.equal((await sendEmail({},"fake",mock(429,{},{"retry-after":"90"}))).retryAfterMs,90000);
    assert.deepEqual(await sendEmail({},"fake",async()=>{throw new Error("secret");}),{kind:"ambiguous",code:"NETWORK_OR_TIMEOUT"});
});

