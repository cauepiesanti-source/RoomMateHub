"use strict";
const clean = (value, max, fallback = "") => typeof value === "string"
    ? (value.replace(/[\u0000-\u001f\u007f]/g," ").trim().slice(0,max) || fallback) : fallback;
const escape = value => value.replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function approvalEmail({firstName, listing, deadline}) {
    const name = clean(firstName, 100, ""); 
    const title = clean(listing.buildingName, 120, "Imóvel em " + clean(listing.address?.neighborhood,120,"localidade informada"));
    const locality = [listing.address?.neighborhood, listing.address?.city, listing.address?.state]
        .map(v => clean(v,120)).filter(Boolean).join(" · ");
    const date = new Intl.DateTimeFormat("pt-BR", {timeZone:"America/Sao_Paulo",dateStyle:"short",timeStyle:"short"}).format(new Date(deadline));
    const greeting = name ? "Olá, " + name + "!" : "Olá!";
    const subject = "RoomMateHub — Sua solicitação foi aprovada!";
    const textContent = [greeting,"Sua manifestação de interesse foi aprovada pelo proprietário.",
        title,locality,"Abra o RoomMateHub e acesse Solicitações para consultar o contato.",
        "Prazo: "+date+" (horário de Brasília). O contato fica disponível por 24 horas a partir da aprovação, enquanto o anúncio estiver ativo.",
        "Esta é uma mensagem automática do RoomMateHub."].filter(Boolean).join("\n\n");
    const htmlContent = '<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"></head>'
        + '<body style="margin:0;background:#f5f3f8;font-family:Arial,sans-serif;color:#27232e">'
        + '<table role="presentation" width="100%" cellspacing="0" cellpadding="0"><tr><td align="center" style="padding:20px 8px">'
        + '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:560px;background:#ffffff;border:1px solid #e3ddea;border-radius:12px">'
        + '<tr><td align="center" style="padding:24px;background:#6650A4;color:#ffffff;font-size:24px;font-weight:bold">RoomMateHub</td></tr>'
        + '<tr><td style="padding:24px;font-size:16px;line-height:1.55">'
        + '<h1 style="font-size:24px;color:#4c397e;margin:0 0 20px">Solicitação aprovada!</h1><p>'+escape(greeting)+'</p>'
        + '<p>Sua manifestação de interesse foi aprovada pelo proprietário do seguinte anúncio:</p>'
        + '<div style="padding:16px;background:#f3effa;border-radius:8px"><strong>'+escape(title)+'</strong>'
        + (locality ? '<div>'+escape(locality)+'</div>' : '')+'</div>'
        + '<p>Abra o aplicativo RoomMateHub e acesse <strong>Solicitações</strong> para consultar o contato do proprietário.</p>'
        + '<div style="padding:16px;border:1px solid #e3ddea;border-radius:8px"><strong>Prazo para consultar o contato</strong><br>'
        + escape(date)+' (horário de Brasília)<br><span style="font-size:14px">O contato fica disponível por 24 horas a partir da aprovação, enquanto o anúncio estiver ativo.</span></div>'
        + '<p style="font-size:12px;color:#625b71;margin-top:24px">Esta é uma mensagem automática do RoomMateHub.</p>'
        + '</td></tr></table></td></tr></table></body></html>';
    return {subject, textContent, htmlContent};
}
module.exports = {approvalEmail};

