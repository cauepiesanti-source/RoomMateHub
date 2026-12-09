# Implantação e recuperação operacional

Referência coletada em 09/12/2026 para roommatehub-74f2f. Execute procedimentos de escrita apenas em um ambiente aprovado. As exportações infra/*.json e subdiretórios descrevem o ambiente em produção. Somente os três arquivos roommatehub*.json de papéis IAM estão no formato de entrada para criação de papéis. Nunca aplique identities.json como política IAM integral.

## Preparar um ambiente novo

1. Registre o aplicativo Android no projeto de destino e obtenha seu google-services.json. Confira o ID antes de usar firebase ou gcloud. Use Node.js 22 e Firebase CLI com suporte a Functions v2. Configure faturamento e limites orçamentários antes da publicação.
2. Habilite Firebase Auth/Identity Toolkit, Firestore, Firebase Rules, Storage e Cloud Storage, Cloud Functions, Run, Cloud Build, Artifact Registry, Eventarc, Pub/Sub, Scheduler, Logging, IAM, IAM Credentials e Secret Manager. infra/project.json diferencia o inventário completo de APIs habilitadas desta lista de dependências. Não é necessário reproduzir todas as APIs do projeto original.
3. Ative login por e-mail/senha e proteção contra enumeração. Configure domínios autorizados, modelos de verificação e recuperação e remetente no console. Crie Firestore Native Standard (default), com a localização decidida antes da criação (nam5 no projeto original). O bucket de fotos observado usa US-EAST1 e classe STANDARD. Crie o bucket Firebase, configure o SDK e verifique o acesso do serviço de Storage ao Firestore para as consultas cross-service das regras.
4. Crie identidades de runtime separadas para interesses, limpeza de interesses, e-mail e limpeza de contas. Separe a identidade de build e a do Scheduler de contas. Os endereços das contas de serviço estão explícitos no código Node: adapte-os ao projeto de destino antes de implantar. Defina o papel do implantador e actAs apenas nas contas utilizadas. Atribua as permissões listadas em infra/iam nos escopos correspondentes. Exemplo Bash, com P igual ao projeto de destino previamente confirmado:

```sh
gcloud iam roles create roommatehubEmailWorker --project="$P" --file=infra/iam/roommatehubEmailWorker.json
gcloud projects add-iam-policy-binding "$P" --member="serviceAccount:roommatehub-email@$P.iam.gserviceaccount.com" --role="projects/$P/roles/roommatehubEmailWorker"
```

   Repita para roommatehubInterestWriter → roommatehub-interests e roommatehubInterestCleanup → roommatehub-interest-cleanup. Os agentes de serviço do Google são provisionados pelas APIs. As contas dedicadas, os papéis personalizados e a política de retenção são escolhas do aplicativo. Consulte os bindings observados antes de conceder acesso; avalie os papéis amplos legados separadamente.
5. Verifique um remetente transacional na Brevo compatível com SENDER em email-outbox.js. Ative o canal transacional e revise rastreamento, franquia e logs no painel do provedor. Crie BREVO_API_KEY e adicione uma versão por meio seguro do Secret Manager. Restrinja secretAccessor ao recurso e à conta de e-mail. Conceda eventarc.eventReceiver à identidade que entrega o evento; no destino, conceda run.invoker apenas a ela. Confira a versão efetiva na configuração da revisão.

## Ordem e comandos seletivos

Execute da raiz, depois de comparar com as regras, índices e serviços existentes e validar em projeto de teste. Em atualização de índices preserve entradas remotas e aguarde READY. Em ambiente novo:

```sh
firebase deploy --only storage --project "$P"
firebase deploy --only firestore:indexes --project "$P"
firebase deploy --only firestore:rules --project "$P"
npm ci --prefix functions/interest-requests
firebase deploy --only functions:interest-requests:processInterestEmail --project "$P"
```

Confira Eventarc em nam5 para o evento written em emailOutbox/{id} do banco default e o destino privado em us-central1. O tópico e a assinatura são transporte gerenciado pelo Eventarc. A CLI cria os recursos vinculados ao trigger; evite provisionar um segundo transporte. Para o restante do codebase, publique apenas os entry points novos/alterados. Em ambiente novo, use o seguinte após verificar o worker:

```sh
for fn in manifestInterest getInterestStates listTenantInterests listOwnerInterests cancelInterest getOwnerContact cleanupExpiredInterests finalizeListingDeletion decideInterest; do
  firebase deploy --only "functions:interest-requests:$fn" --project "$P" || exit 1
done
```

A função onSchedule gera a tarefa horária. Confira OIDC, invocador e fuso no [inventário Scheduler](../infra/scheduler/jobs.json). As oito callables aceitam chamadas do SDK com autorização aplicada pelo código. Para cleanupExpiredInterests e processInterestEmail confira as políticas de invocação por serviço e a ausência de acesso anônimo antes de liberar o cliente.

**Limpeza de contas.** Serviço independente do firebase.json. Implante com origem em cloud-run/cleanup-unverified-accounts, entry point cleanupUnverifiedAccounts, Gen2 HTTP, Node.js 22, us-central1, ingresso interno e invocação privada. Reproduza buildIdentity, CPU, memória, concorrência e timeout da [revisão](../infra/cloud-run/revisions.json). Conceda run.invoker à identidade roommatehub-scheduler exclusivamente no serviço. Crie uma única tarefa POST a cada 30 minutos, deadline de 600 s, OIDC com audience igual à URI do serviço sem barra final. Em ambiente novo comece com corpo JSON {"dryRun":true}; o projeto auditado usa false. Validar exclusões com contas sintéticas é uma decisão operacional separada.

**Artefatos.** O repositório Docker gcf-artifacts acompanha o build gerenciado. [A política efetiva](../infra/artifact-registry/repository.json) expira pacotes com os dez prefixos definidos após 1209600 segundos. Ao recriar, derive os prefixos do projeto de destino e preserve as demais políticas antes de aplicar qualquer atualização. A função independente não consta nesses dez prefixos.

## Verificação e rollback

Compare as releases de regras, estados ACTIVE, índices READY e IAM específicos do serviço e do segredo. Confira os dois jobs e o trigger no projeto alvo. Teste login, manifestação, decisão e arquivamento com contas sintéticas; para e-mail confira separadamente outbox, aceitação na Brevo e recebimento em caixa autorizada. Confira os registros operacionais sem exportar payloads ou dados pessoais.

Antes de qualquer publicação guarde o commit, a revisão por função e os IDs das releases de regras. Se a aprovação começar a gerar notificações incorretas, priorize reverter o produtor decideInterest para a versão compatível, depois reconcilie a fila antes de reativar processamento. Reimplante seletivamente do commit conhecido e restaure regras anteriores apenas após teste de compatibilidade com a versão Android. Reverter código não desfaz dados, e-mails enviados ou exclusões. Nunca use o inventário parcial como política IAM substitutiva.
