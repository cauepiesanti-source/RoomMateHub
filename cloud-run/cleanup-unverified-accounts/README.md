# Limpeza de contas não verificadas (Cloud Run)

Esta função HTTP privada é implantada separadamente do codebase Firebase. Consulte [o guia operacional](../../docs/deployment.md) e [as revisões observadas](../../infra/cloud-run/revisions.json). O job implantado possui dryrun no nome e envia dryRun=false. As etapas a seguir descrevem a configuração inicial de um ambiente isolado.

1. No Firebase Console do projeto correto, publique as regras firestore.rules e storage.rules da branch.
2. Em IAM, configure a identidade de runtime (roommatehub-cleanup-ro no ambiente observado), com os papéis Firebase Authentication Admin (roles/firebaseauth.admin) e Cloud Datastore User (roles/datastore.user). Crie também roommatehub-scheduler, sem papéis no projeto.
3. No Cloud Run, crie uma função HTTP Node.js 22, exija autenticação e use a conta dedicada de runtime como identidade de execução. Selecione região compatível com seu projeto; configure máximo de 1 instância, concorrência 1, mínimo 0 e timeout 540 s.
4. No editor de código, copie index.js, expiry.js e package.json deste diretório. Entry point: cleanupUnverifiedAccounts. Implante. Não habilite acesso público.
5. No serviço, conceda Cloud Run Invoker (roles/run.invoker) especificamente à conta roommatehub-scheduler.
6. No Cloud Scheduler, crie tarefa HTTP POST com cron */30 * * * *, fuso America/Sao_Paulo, URL do Cloud Run, token OIDC da conta roommatehub-scheduler, audience igual à URL do serviço, Content-Type: application/json e deadline de 600 s.
7. Use body {"dryRun":true}, execute manualmente e confira os logs. Só depois de validar no ambiente de teste altere para {"dryRun":false}.

A limpeza usa a criação registrada no Authentication e não o horário do aparelho. Contas por senha têm no mínimo 30 minutos; a exclusão costuma ocorrer entre 30 e 60 minutos. Contas verificadas ou com outros provedores são preservadas. Não existe delete condicional atômico no Auth; há uma janela pequena de concorrência entre a última leitura e a exclusão. Marcadores privados permitem retomar falhas e impedem a recriação do perfil com token antigo. A limpeza remove o documento users/{uid}, não subcoleções ou anúncios preexistentes. Não execute contra dados legados que precisem ser preservados.

## Validação

- Testes unitários locais: node --test expiry.test.js (não exigem credenciais).
- Compile o Android e teste os cadastros Owner e Tenant, login antes/depois de confirmar, reenvio, contagem regressiva e retomada da sessão.
- Teste as regras antes de publicar a função; valide o acesso a anúncios e imagens com usuários verificados e não verificados.
- Confirme no projeto de teste que a execução real remove somente contas elegíveis e seus perfis; verifique os logs de falhas.
- Não adicione chaves JSON ou credenciais ao Git.
