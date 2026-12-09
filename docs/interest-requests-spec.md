# RoomMateHub — solicitações de interesse

## Regras aprovadas

1. Pendentes expiram em 7 dias após criação.
2. Contato disponível por 24 horas a partir da aprovação.
3. Histórico por 7 dias a partir da decisão.
4. Rejeição impede nova manifestação para o mesmo anúncio permanentemente.
5. Após aprovação, nova manifestação só após 7 dias.
6. Tenant pode cancelar apenas pendentes.
7. Não há limite de aprovações por anúncio.
8. Decisões são definitivas.
9. A entrada em DELETING encerra as pendentes vigentes por sete dias (CLOSED).
10. A exclusão preserva decisões até o prazo original e revoga imediatamente o contato.
11. Owner consulta perfil atualizado do Tenant.
12. Tenant consulta contato atualizado do Owner enquanto autorizado.
13. Confirmar interesse e informar quais dados serão compartilhados.
14. Confirmar aprovação/rejeição.
15. Pendentes ordenadas da mais antiga para a mais recente.
16. E-mail somente após aprovação (sem incluir contato).

Dados autorizados: nome e sobrenome, idade (calculada no servidor, sem nascimento completo), profissão, escolaridade, cidade/estado, descrição, animais, fumante, veículo, nacionalidade, sexo, estado civil e filhos. Não compartilhar CPF, RG, telefone do Tenant, e-mail do Tenant, nascimento completo ou CEP. Nenhum filtro/ranking automatizado por características pessoais. Antes da produção, revisar necessidade e conformidade LGPD dos campos pessoais e regras antidiscriminação. O consentimento da interface não substitui essa avaliação.

Interface: contagem de pendentes no menu Owner e no seletor de anúncios, cronômetro de acesso ao contato, sem push ou atalhos externos.

## Modelo / segurança

interestRequests/{pairId}: hash SHA-256 de JSON [tenantId, listingId], um registro corrente por par; generationId UUID renovado a cada manifestação; ownerId vindo de listings, consentVersion=1, status, createdAt, expiresAt; decisão futura acrescenta decidedAt e contactExpiresAt. Todas as operações privilegiadas via callable functions; nenhuma leitura/escrita direta do cliente nas novas coleções. Não armazenar cópia de perfil/contato. O backend futuro verifica estado ACTIVE, titularidade, participação, geração e prazo em cada operação. Retornar somente projeções permitidas. Não expor users a outros usuários.

interestRejections/{pairId}: marcador mínimo permanente tenantId/listingId (sem perfil, contato ou histórico de decisão). Criado atomicamente com REJECTED; não expira enquanto existir o anúncio; excluir quando anúncio for excluído. Necessário para conciliar rejeição definitiva com histórico de 7 dias. Futuro processo de exclusão de conta deve limpar registros vinculados à conta.

Expiração lógica via horário do servidor; limpeza convencional por Cloud Scheduler/Cloud Run, não TTL. Após expiração de PENDING ou cancelamento, assumir nova manifestação permitida se anúncio ativo e sem rejeição. Após APPROVED, bloquear até expiresAt; REJECTED mantém bloqueio mesmo após limpeza. Limpeza futura deve reler generationId e expiresAt em transação para não apagar manifestação renovada. Exclusão futura deve bloquear acesso assim que DELETING e remover solicitações, marcadores e notificações vinculadas com operação idempotente antes de concluir a exclusão. Enquanto essa integração não estiver pronta, testar este incremento somente com anúncios de teste mantidos ativos; não habilitar o recurso em produção.

## Commit 1

- Cloud Functions callable v2: manifestInterest, getInterestStates; região us-central1, minInstances=0, maxInstances=3, 256 MiB; Node 22.
- SDK Android firebase-functions via BoM existente. Botão e diálogo; refresh ao entrar no feed/quando IDs mudam, atualização manual, falha desabilita botão até confirmar estado. Não há aprovação, cancelamento, histórico, e-mail ou limpeza física neste incremento.
- Criação transacional, idempotente para uma solicitação vigente, baseada em hora do servidor; retorno somente estado próprio.
- Não alterar firestore.rules, storage.rules, firebase.json, índices, Cloud Run/Scheduler existentes neste commit: configuração e deploy delegados ao Codex.
- Antes de publicar, Codex deve verificar que accountType não pode ser alterado pelo cliente após cadastro (as regras atuais permitem update amplo no próprio perfil). Preservar criação legítima e edição de campos existentes. Negar acesso direto a interestRequests e interestRejections; o Admin SDK não depende dessas regras. Não habilitar App Check obrigatório sem configurar cliente/emuladores; avaliar antes de produção.
- Emuladores: testar anônimo, não verificado, Owner, Tenant de outro UID, anúncio indisponível, tentativa de forjar UID, payload inválido, duas manifestações concorrentes, repetição após timeout, estado expirado, rejeição permanente simulada e bloqueio de acesso direto. Rodar node --test e gradlew testDebugUnitTest; Android real após deploy.

## Próximos incrementos

2. Solicitações Tenant, cancelamento e histórico.
3. Confirmações Owner, perfil atualizado com projeção e contadores; decisão transacional e marcador de rejeição.
4. Contato atualizado por 24h, endpoint sem cache persistente e cronômetro.
5. Integrar exclusão de anúncio e limpeza de prazos por Scheduler (sem TTL); garantir invisibilidade lógica imediata e limpeza física recuperável.
6. E-mail aprovado via outbox e provedor com franquia gratuita; sem contato no e-mail, idempotência e retry.
7. Validação integrada de segurança, concorrência e privacidade.

## Incrementos 2–4 agrupados para deploy único

- listTenantInterests / listOwnerInterests: páginas de 50, filtro de expiração no servidor e anúncio ACTIVE. Índices compostos necessários: tenantId ASC + expiresAt ASC; ownerId ASC + expiresAt ASC (ordem implícita __name__ ASC). Cliente agrega páginas até limite explícito de segurança de 10 mil registros; não trunca silenciosamente.
- cancelInterest / decideInterest: transação, geração atual, titularidade, validade PENDING e anúncio ACTIVE. REJECTED grava marcador permanente atomicamente.
- getOwnerContact: consulta individual de contato atual, somente Tenant aprovado e dentro do prazo; e-mail atual do Auth (requer firebaseauth.users.get), telefone atual do perfil. Sem persistência no cliente; prazo conservador baseado em elapsedRealtime, reconsulta a cada 30s enquanto aberto. Contato já visto pode ser copiado pelo usuário; revogação imediata no servidor para novas consultas, UI atualiza periodicamente.
- finalizeListingDeletion: chamado pelo Android depois de remover fotos. Arquiva solicitações vigentes e remove marcadores de rejeição antes de excluir o documento. Codex deve negar exclusão direta de DELETING pelo cliente, preservando exclusão de CREATING. O fluxo antigo de Android não finaliza exclusões após esta regra; atualizar app de teste junto com deploy.
- cleanupExpiredInterests: função agendada privada a cada 60 minutos, sem TTL. Exclui até 500 solicitações expiradas por execução, revalida geração e prazo em transação; também tenta limpar solicitações/rejeições de até 20 anúncios DELETING. Não apaga o documento do anúncio nem fotos no agendamento. Marcadores de rejeição de anúncios ativos permanecem. A remoção física de documentos pode atrasar se houver backlog ou falha; acesso lógico expira no prazo.
- Solicitações são atualizadas ao entrar, manualmente e a cada minuto na tela ativa. Contadores no menu Owner e seletor; seletor apresenta anúncios que possuem solicitações vigentes. Sem armazenamento persistente de contato/perfil compartilhado; e-mail ainda pendente.
- IAM: papel atual do serviço precisa de datastore.entities.list e datastore.entities.delete, e acesso limitado de leitura do Firebase Auth para consulta de e-mail atual. Preferir identidade dedicada para limpeza privada, se possível. Não ampliar para papéis Owner/Editor.
- Preservar a função cleanup-unverified-accounts e sua agenda. Apenas uma nova tarefa de Scheduler, invocação autenticada IAM. Regras das coleções novas continuam negando acesso direto.

## Configuração dos incrementos 2–5

Projeto `roommatehub-74f2f`, região `us-central1`, codebase `interest-requests`. As oito callables usam a identidade `roommatehub-interests` e verificam o token Firebase e o perfil na aplicação. Seu papel personalizado `roommatehubInterestWriter` contém `datastore.databases.get`, `datastore.entities.{get,list,create,update,delete}` e `firebaseauth.users.get`.

A função agendada usa a identidade dedicada `roommatehub-interest-cleanup`. O papel `roommatehubInterestCleanup` contém `datastore.databases.get` e `datastore.entities.{get,list,update,delete}`. O Scheduler usa OIDC com essa identidade e `roles/run.invoker` no serviço individual. O intervalo é de 60 minutos, com zero instâncias mínimas e uma máxima. A política de retenção de artefatos do incremento usa prefixos de pacote por função e prazo de 14 dias.

Para testar exclusão use um cliente que contenha `cf57607` ou posterior. O cliente remove as fotos e chama `finalizeListingDeletion`; a regra permite ao cliente excluir diretamente somente `CREATING`. Uma exclusão iniciada por uma versão antiga pode ser retomada pela versão atual.

## Histórico após exclusão

O timestamp de servidor `updatedAt` da transição irreversível para `DELETING` fixa `listingDeletedAt` e, para pendentes vigentes, `closedAt` e `expiresAt` (+7 dias). Decisões conservam seus prazos. O resumo contém somente título e localidade. A limpeza horária e a finalização compartilham o arquivamento idempotente; a limpeza física respeita a geração e a expiração. As consultas continuam restritas aos participantes. Fotos são removidas pelo fluxo Android existente.

## Notificações de aprovação — Outbox / Brevo

Somente APPROVED cria emailOutbox/{sha256(tipo, requestId, generationId)} atomicamente com a decisão.
O Android não muda. processInterestEmail é trigger Firestore v2 onDocumentWritten,
us-central1, Node 22, 256 MiB, min 0/max 1, concorrência 1, timeout 120 s; reage apenas à criação
ou mudança de dispatchVersion. Scheduler existente recupera registros devidos e purga em 14 dias
após aprovação; não usa o segredo. Sem novo job. Consulta de fila usa índices de campo único
nextAttemptAt, purgeAt e listingId com ordem implícita por documento; sem índice composto novo.

A identidade roommatehub-email tem apenas datastore.databases.get, datastore.entities.get/create/update
e firebaseauth.users.get como permissões candidatas (confirmar transações e quota no ambiente real);
secretAccessor somente em BREVO_API_KEY. Verificar identidade Eventarc, run.invoker no serviço
individual, eventarc.eventReceiver e agentes gerenciados; não conceder Owner/Editor. A identidade
de limpeza continua sem acesso ao segredo. O controle emailOutboxControl/rollingQuota reserva
cada tentativa HTTP atomicamente com o lease; máximo 280 em janela móvel de 24h. Não é contador
de créditos Brevo e não cobre outros clientes da mesma conta. Ambas as coleções negadas ao Android.

Máximo de 3 tentativas totais, lease de 120s e POST de 10s.
Nos testes reais relatados pelo operador em 09/12/2026, headers.IdempotencyKey (I maiúsculo)
produziu duas entregas; headers.idempotencyKey (i minúsculo) produziu uma entrega e HTTP 400
duplicate_parameter na repetição imediata do mesmo payload individual. O código utiliza
exclusivamente a propriedade minúscula e o generationId (UUID).
A duração real da janela ainda não foi medida. Validar repetição com o mesmo payload/UUID
após pelo menos 10 minutos antes de publicar decideInterest; se falhar, manter a política
conservadora sem reenvio ambíguo do commit 401ee1a e interromper o deploy para revisão.
Timeout/5xx têm retries de 2/5s, com janela interna de 10min desde a primeira reserva incerta,
sem renovar a janela. Considerar o timeout HTTP antes de cada POST. Uma reserva abandonada
pode ser recuperada somente dentro da janela, com versão de idempotência 2 e HMAC idêntico
do payload (incluindo endereço atual); caso contrário, UNCERTAIN. A reserva anterior pode ter
sido aceita mesmo sem registro do resultado. Duplicidade após tentativa ambígua verificada
é registrada como ACCEPTED com motivo IDEMPOTENT_DUPLICATE, sem inventar messageId.
Duplicidade inesperada na primeira tentativa encerra em UNCERTAIN. HTTP 429 usa backoff
mínimo de 1/5min e recuperação horária; se havia ambiguidade anterior, não apaga sua janela
nem seu HMAC. A recuperação horária nunca reenvia após o limite de 10min.
Nenhum endereço do destinatário ou corpo é persistido; consulta Auth e perfil a cada tentativa.
ACCEPTED não significa entregue. Sem webhook, link, imagem ou tracking próprio.
Verificar no painel desativação de tracking, remetente efetivo, ativação e idempotência real
do endpoint individual ANTES de uso além das contas de teste. Fontes:
https://developers.brevo.com/reference/send-transac-email
https://developers.brevo.com/changelog/2021/11/10
https://developers.brevo.com/docs/heterogenous-versions-batch-emails

A exclusão tenta cancelar PENDING/RETRY na finalização, no máximo 300 documentos por chamada;
falha nessa etapa não impede a exclusão. A recuperação trata o restante. PROCESSING pode estar
em voo, portanto não é sobrescrito. DELETING/ausência/geração inválida e prazo original são revalidados antes do POST,
e pela recuperação. Não há atomicidade entre a última leitura e a aceitação externa.
O e-mail informa o horário de Brasília e não contém o contato. Entrega tardia pelo provedor é possível.
Não repetir registros UNCERTAIN manualmente sem investigação do painel.

Deploy somente após validação local (npm ci, npm test, emulator e mocks), verificação do banco
e IAM, regras e trigger. Publicar processInterestEmail antes de decideInterest; preservar
os jobs e demais funções. Não publicar todo o projeto indiscriminadamente.
