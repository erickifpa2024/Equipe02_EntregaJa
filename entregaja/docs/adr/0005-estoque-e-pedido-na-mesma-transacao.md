# ADR 0005 — Estoque e pedido na mesma transação, em vez de consistência eventual

**Situação:** aceita
**Data:** 17/12/2026
**Equipe:** Equipe 02 — Erick Andrew, Ícaro Farias, Ícaro Mac-culloch e Rodrigo Loureiro

## Contexto

Fechar um pedido baixa o estoque de cada item. O sistema não pode vender o que não tem, nem deixar um pedido gravado com o estoque sem baixar, nem o contrário. Dois clientes também podem disputar o último item ao mesmo tempo. Esse é o requisito de consistência mais importante do EntregaJá.

## Decisão

Fechar o pedido e baixar o estoque acontecem na mesma transação. O `PedidoService.criar` é `@Transactional` e chama `CatalogoFachada.baixarEstoque` para cada item. Se faltar estoque de qualquer item, a regra do domínio (`Produto.baixarEstoque`) lança erro, e a transação desfaz tudo: nada é gravado. Para a disputa pelo último item, `Produto` tem um campo `@Version` (bloqueio otimista). O cancelamento também é transacional: o `PedidoService.cancelar` devolve os itens ao estoque (`reporEstoque`) junto com a mudança de status.

## Alternativas consideradas

- **Consistência eventual, com um evento para baixar o estoque depois.** Permitiria separar o catálogo em outro serviço. Mas abriria uma janela em que o pedido existe e o estoque ainda não baixou. Uma venda sem estoque teria que ser corrigida depois, com cancelamento e compensação.
- **Baixar o estoque só depois do pagamento.** O cliente poderia pagar por um item que acabou durante o pagamento, e o dinheiro teria que ser devolvido.
- **Ler o estoque e gravar a baixa em operações separadas, sem trava.** É simples, mas dois pedidos simultâneos poderiam ler o mesmo estoque e vender mais do que existe.

## Consequências

- **Ganho:** nunca existe pedido sem a baixa correspondente no estoque, nem baixa sem pedido. Quem recebe "estoque insuficiente" não deixa nada gravado.
- **Ganho:** o cancelamento devolve o estoque no mesmo ato, e o código é simples de testar.
- **Custo:** o catálogo e o pedido precisam estar no mesmo processo e no mesmo banco, então o catálogo não pode virar um serviço separado agora. Por isso só o pagamento foi separado (ADR 0003): ele não participa dessa transação.
- **Custo:** sob disputa pelo mesmo produto, a trava otimista faz uma das transações falhar, e o cliente precisa tentar de novo. Hoje esse conflito não tem tratador específico no `TratadorDeErros`, então a resposta seria o erro genérico do servidor, e não um 409. É uma melhoria pendente.
- **Como verificar:** o teste `semEstoqueResponde422ENaoGravaNada` (nada gravado quando falta estoque), `fechaPedidoEBaixaOEstoque`, `missao1_cancelarDevolveOsItensAoEstoque` e, no domínio, `recusaVenderMaisDoQueTemEmEstoque`. A trava `@Version` está em `Produto.versao`, mas não há teste automatizado de concorrência.
