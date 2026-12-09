# Arquitetura do RoomMateHub

O aplicativo restaura a sessão pelo Firebase Auth e resolve o tipo de conta pelo perfil privado users/{uid}. A biometria local protege a interface no aparelho. As regras no servidor verificam a identidade do requisitante independentemente do estado da interface.

| Origem → destino | Responsabilidade |
|---|---|
| Android → Authentication | Cadastro por senha, verificação por link, recuperação e sessão |
| Android → Firestore / Storage | Perfil próprio, anúncios e fotos; autorização nas regras versionadas na raiz |
| Android → oito callables em us-central1 | Solicitações, decisões, contato e conclusão da exclusão |
| Firestore → Eventarc → processInterestEmail → Brevo | Entrega assíncrona da notificação de aprovação |
| Scheduler → cleanupExpiredInterests | Expiração física, retomada do arquivamento e manutenção da fila |
| Scheduler → cleanup-unverified-accounts | Varredura das contas por senha sem verificação e compensação de remoções |

**Cadastro e verificação.** O UID identifica a conta no Auth e o perfil no Firestore. O usuário confirma o link enviado pelo Firebase; o aplicativo atualiza o estado da conta/token. O backend exige e-mail verificado para as operações protegidas. O job de contas consulta a criação registrada pelo Auth, verifica elegibilidade e usa pendingAccountCleanup/{uid} para retomar a remoção de contas e perfis em caso de falha.

**Anúncios.** Cada documento listings/{id} pertence ao ownerId. Contém revisão e caminhos ordenados das fotos em listing-images/{ownerId}/{listingId}/. A criação passa por CREATING e ACTIVE. Na exclusão, DELETING bloqueia novas manifestações e contato. O cliente remove as fotos e chama finalizeListingDeletion, que verifica titularidade, arquiva solicitações, remove marcadores e finaliza o documento de forma repetível. A varredura pode retomar o arquivamento de um anúncio interrompido.

**Solicitações.** manifestInterest e getInterestStates operam sobre o par Tenant/anúncio. listTenantInterests e listOwnerInterests paginam pelo participante e prazo. cancelInterest e decideInterest verificam titularidade, estado e geração. interestRequests guarda o ciclo de vida, interestRejections impede remanifestação após rejeição. O contato depende de getOwnerContact, aprovação vigente e anúncio ativo; expira em 24 horas. Ao excluir o anúncio, o resumo preserva título e localidade. Pendentes passam a CLOSED por sete dias a partir da transição, decisões preservam o vencimento anterior.

**Notificação.** A transação de aprovação cria uma entrada determinística em emailOutbox. Eventarc entrega alterações de emailOutbox/{id} ao worker por transporte Pub/Sub gerenciado. O worker verifica geração, prazo, anúncio e destinatário atual no Auth, usa lease e reserva uma tentativa em emailOutboxControl/rollingQuota. O POST individual usa headers.idempotencyKey. O limite é 280 tentativas por janela móvel de 24 horas. Até três tentativas com equivalência do payload por HMAC e janela de dez minutos desde a primeira incerteza. A recuperação e a purga reutilizam a agenda horária. A aceitação pelo provedor e a entrega na caixa são etapas distintas. A aprovação independe do resultado do envio.

## Correspondência com as revisões implantadas

O inventário em [infra](../infra/project.json) corresponde à auditoria de 9 de dezembro de 2026, base Git 3ef85b9. Foram lidos os arquivos de origem das onze funções na geração indicada em [revisions.json](../infra/cloud-run/revisions.json). [source-comparison.json](../infra/cloud-run/source-comparison.json) compara os arquivos incluídos no ZIP ao checkout, com SHA-256 do texto normalizado para LF. Testes e documentação locais podem estar fora do pacote por configuração.

Seis callables (manifestInterest, getInterestStates, getOwnerContact, listOwnerInterests, listTenantInterests e cancelInterest) carregam o pacote anterior ao outbox. Seus index.js, workflow.js e cleanup.js correspondem a bc26b60. Os demais arquivos presentes nesses pacotes correspondem ao checkout. Os arquivos distribuídos para as outras cinco funções correspondem ao repositório. Isto é compatível com implantações seletivas. Para uniformizar pacotes, primeiro valide cada entry point em homologação e aprove separadamente qualquer republicação. Os testes e o código mais recente permanecem no Git.

O ZIP da limpeza de contas contém package.json e os arquivos JS, sem lockfile. As versões transitivas exatas instaladas dentro da imagem não foram recuperadas. O lockfile de interest-requests corresponde aos pacotes implantados. Um novo npm install para a limpeza resolveria novamente os intervalos de versão. Para fixá-los futuramente, compare a árvore da imagem original ou seu SBOM e revise a resolução em uma mudança própria.
