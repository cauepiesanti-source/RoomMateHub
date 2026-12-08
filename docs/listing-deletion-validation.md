# Exclusão definitiva de anúncios

A exclusão é irreversível após a transição ACTIVE → DELETING. O Owner pode concluir uma exclusão interrompida; não existe pausa, restauração ou reativação. DELETING permanece no Firestore até a limpeza das fotos referenciadas. Os Tenants continuam consultando exclusivamente ACTIVE. A consulta do Owner usa ownerId + status in [ACTIVE, DELETING] + createdAt DESC, reutilizando o índice existente.

## Publicação

Publicar somente `firestore.rules` e `storage.rules` no projeto confirmado do RoomMateHub. Validar antes em ambiente de teste; preservar os índices e a rotina de limpeza de contas. Nenhum índice novo está previsto. Idealmente publicar Storage primeiro, depois Firestore, e só então testar o novo Android.

## Matriz de validação

- Owner com e-mail verificado: confirmação cancelada não altera o anúncio.
- Owner: excluir anúncio próprio com zero fotos e com oito fotos; após sucesso, documento ausente e caminhos referenciados ausentes no Storage.
- Tenant online: anúncio desaparece após a transição DELETING; não consegue ler documento DELETING nem baixar suas imagens do servidor.
- Tenant, outro Owner e conta não verificada: negar transição, exclusão e remoção das fotos do anúncio.
- Owner: negar exclusão direta de ACTIVE; permitir ACTIVE → DELETING somente preservando conteúdo e caminhos e incrementando revisão; negar reativação/edição de DELETING.
- Storage: negar remoção de imagens referenciadas por ACTIVE; permitir limpeza pelo Owner em DELETING; negar uploads novos em DELETING.
- Falha após marcação, após remover uma foto ou antes da remoção do documento: preservar DELETING e todos os caminhos; reabrir app e concluir. Objetos ausentes são tratados como já removidos.
- Edição concorrente: se edição confirmar primeiro, confirmação de exclusão antiga é rejeitada pela revisão. Se exclusão marcar primeiro, edição não pode finalizar.
- Dois Owners autenticados com o mesmo UID em dispositivos diferentes: retomadas simultâneas devem ser idempotentes.
- Verificar que criação, edição, leitura dos feeds e limpeza de contas continuam funcionando.

## Limitações

A limpeza pelo cliente trata os caminhos referenciados no documento, não enumera objetos antigos sem referência. Um upload previamente iniciado, uma falha ambígua ou um encerramento abrupto durante edição pode deixar órfãos não referenciados; um processo administrativo de limpeza pode ser acrescentado depois. As regras do Firestore não conseguem verificar objetos do Storage, portanto não podem garantir que um cliente modificado limpe fotos antes de excluir DELETING. O cache offline pode exibir uma versão anteriormente sincronizada até reconectar; o servidor não autoriza novas leituras por Tenants em DELETING.
