"use strict";
const test=require("node:test"),assert=require("node:assert/strict");
const {approvalEmail}=require("./email-template");
test("HTML escapes input, includes exact original Brazilian deadline and no private contact",()=>{
    const result=approvalEmail({firstName:"<script>",listing:{buildingName:"A & B",address:{city:"Curitiba",street:"PRIVATE_STREET"},
        phone:"PRIVATE_PHONE",email:"PRIVATE_EMAIL"},deadline:Date.UTC(2026,11,10,17,30)});
    assert.ok(result.htmlContent.includes("&lt;script&gt;"));assert.ok(!result.htmlContent.includes("<script>"));
    assert.ok(result.htmlContent.includes("A &amp; B"));assert.ok(result.textContent.includes("14:30"));
    assert.ok(result.textContent.includes("24 horas"));assert.ok(!JSON.stringify(result).includes("PRIVATE_"));
    assert.ok(!result.htmlContent.includes("<img"));assert.ok(!result.htmlContent.includes("href="));
});

