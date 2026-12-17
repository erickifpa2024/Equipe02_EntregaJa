# ADR 0004 — Idempotência do pagamento: a chave fica no pedido e no serviço

**Situação:** aceita
**Data:** 17/12/2026
**Equipe:** Equipe 02 — Erick Andrew, Ícaro Farias, Ícaro Mac-culloch e Rodrigo Loureiro

## Contexto

Uma requisição de pagamento pode chegar mais de uma vez: o cliente clica duas vezes, ou a rede cai e o aplicativo reenvia a mesma requisição. Sem proteção, o cliente é cobrado duas vezes. A solução é a chave de idempotência: o cabeçalho `Idempotency-Key` identifica uma tentativa, e a mesma chave significa a mesma tentativa.

Com o pagamento em outro serviço (ADR 0003), surgiu a pergunta: onde guardar a chave? Há um caso difícil. O serviço pode cobrar o cliente e a resposta se perder no caminho. A API recebe um timeout e não sabe se a cobrança aconteceu.

## Decisão

A chave é guardada em dois lugares, cada um com um papel:

- **No pedido.** `Pedido.registrarPagamento` grava `chavePagamento` na mesma transação que muda o status para `PAGO`. Se a mesma chave chegar de novo, o `PedidoService.pagar` devolve o pedido sem chamar o gateway.
- **No serviço de pagamento.** O `CobrancaController` guarda o resultado de cada chave já atendida e devolve esse mesmo resultado se a chave se repetir, sem criar outra cobrança.

A chave é criada pelo cliente (a tela gera uma com `crypto.randomUUID()`) e enviada no cabeçalho. Sem o cabeçalho, a API responde 400.

## Alternativas consideradas

- **Guardar só no pedido.** Protege o reenvio depois que o pagamento foi registrado. Mas no caso do timeout, o pedido ainda não tem chave gravada, e o reenvio chamaria o serviço como se fosse uma tentativa nova. Poderia cobrar de novo.
- **Guardar só no serviço de pagamento.** Protege contra a cobrança duplicada, mas o `PedidoService` não saberia que o pedido já foi pago. Cada reenvio atravessaria a rede até o serviço, e o pedido dependeria de um sistema externo para uma informação que é dele.
- **Tabela de chaves em banco, ou um cache externo.** Guarda as chaves de forma duradoura e resolveria o problema do reinício. Mas exigiria um banco no serviço de pagamento. É infraestrutura demais para esta fase.

## Consequências

- **Ganho:** no caso do timeout, o reenvio com a mesma chave é seguro. O serviço devolve o resultado que já tinha, sem cobrar de novo.
- **Ganho:** reenvios de pedidos já pagos são resolvidos dentro da API, sem chamar o serviço.
- **Custo:** as chaves do serviço ficam só em memória. Se ele reiniciar, esquece todas, e um reenvio de um pedido ainda não pago pode ser cobrado de novo. O mapa também cresce sem limite, porque não há expiração.
- **Custo:** o serviço guarda também o resultado recusado. Para tentar outra forma de pagamento depois de uma recusa, é preciso usar outra chave.
- **Custo:** a tela gera uma chave nova a cada clique. Então um clique duplo não é barrado pela chave, e sim pelo status do pedido: o segundo pedido de pagamento recebe 422, "Pedido não está aguardando pagamento".
- **Custo:** são dois lugares para manter coerentes, e o pedido guarda uma chave só, a do pagamento que o deixou `PAGO`.
- **Como verificar:** os testes `missao2_mesmaChaveNaoCobraDuasVezes`, `missao2_semChaveDeIdempotenciaResponde400` e `missao2_pedidoJaPagoNaoAceitaOutroPagamento`. No serviço sozinho, repetir o mesmo `curl` com a mesma `Idempotency-Key` devolve o mesmo `codigoAutorizacao`, e uma chave nova devolve outro código.
