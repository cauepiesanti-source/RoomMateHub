# Cenários recuperados para emuladores

Execute da raiz, após npm ci --prefix functions/interest-requests. Use Firebase CLI, JDK 21 e emuladores vazios, sem importar dados de produção. Abra uma execução independente por cenário, com projeto demo-roommatehub e hosts loopback. Os scripts falham se o ambiente esperado não estiver configurado. O transporte Brevo é simulado.

```sh
firebase emulators:exec --only auth,firestore --project demo-roommatehub "node infra/scripts/email-outbox.cjs"
firebase emulators:exec --only auth,firestore --project demo-roommatehub "node infra/scripts/listing-rules.cjs"
firebase emulators:exec --only firestore --project demo-roommatehub "node infra/scripts/pagination.cjs"
firebase emulators:exec --only firestore,storage --project demo-roommatehub "node infra/scripts/archived-history.cjs"
```

Cobertura: concorrência da aprovação, idempotência, quota e privacidade da fila; ciclo e revisão dos anúncios; retomada de varredura e paginação; retenção do histórico e remoção de foto sintética. As contas e registros dos cenários são descartáveis. Os testes unitários documentados no README principal não exigem emulador. Os scripts históricos de publicação com caminhos de máquina e as simulações anteriores ao arquivamento foram substituídos pelo procedimento em docs/deployment.md e pelos cenários vigentes.
Para autenticação, concorrência e rejeição permanente: `firebase emulators:exec --only firestore --project demo-roommatehub "node infra/scripts/interest-creation.cjs"`.
