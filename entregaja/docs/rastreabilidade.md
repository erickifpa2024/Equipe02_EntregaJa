# Matriz de rastreabilidade — EntregaJá, Equipe 02

Liga cada requisito à decisão que o atende, ao lugar do código onde ela aparece e ao teste ou à demonstração que mostra que funciona. As decisões estão em [`docs/adr/`](adr/). Os nomes de classes e de testes são os do repositório.

| Requisito | Decisão | Onde está no código | Como se verifica |
|---|---|---|---|
| Não vender item sem estoque | Estoque e pedido na mesma transação ([ADR 0005](adr/0005-estoque-e-pedido-na-mesma-transacao.md)); a regra fica no domínio; trava otimista contra a disputa pelo último item | `PedidoService.criar`, `CatalogoService.baixarEstoque`, `Produto.baixarEstoque`, `Produto.versao` (`@Version`) | teste `semEstoqueResponde422ENaoGravaNada`; teste `recusaVenderMaisDoQueTemEmEstoque` (`ProdutoTest`) |
| Não cobrar duas vezes | Chave de idempotência guardada no pedido e no serviço de pagamento ([ADR 0004](adr/0004-idempotencia-do-pagamento.md)) | `PedidoController.pagar` (cabeçalho `Idempotency-Key`), `PedidoService.pagar`, `Pedido.registrarPagamento`, `CobrancaController.cobrar` (no `pagamento-service`) | testes `missao2_mesmaChaveNaoCobraDuasVezes` e `missao2_semChaveDeIdempotenciaResponde400`; no serviço, o mesmo `curl` com a mesma chave devolve o mesmo `codigoAutorizacao` |
| Falha no pagamento não derruba o catálogo | Pagamento em serviço separado, com timeout de 2 s e 3 s e falha tratada como recusa ([ADR 0003](adr/0003-pagamento-em-servico-separado.md)) | `GatewayPagamentoHttp.cobrar`, `PedidoService.pagar` (resultado não aprovado vira 422), perfil `servicos` | demonstração: derrubar o `pagamento-service`, conferir que o catálogo e os pedidos funcionam e que o pagamento responde 422 |
| Trocar a forma de cobrar sem mexer na regra do pedido | Módulos só se falam por interface ([ADR 0002](adr/0002-modulos-se-falam-por-interface.md)) | interface `GatewayPagamento`; implementações `GatewayPagamentoSimulado` e `GatewayPagamentoHttp`; `PedidoService` só conhece a interface | `.\mvnw test` passa com o gateway simulado; com o perfil `servicos` entra o HTTP sem alterar o `PedidoService` |
| Cancelar devolve o estoque e não cancela duas vezes | Regra no domínio; o serviço repõe o estoque na mesma transação | `Pedido.cancelar`, `PedidoService.cancelar`, `CatalogoFachada.reporEstoque` | testes `missao1_cancelarDevolveOsItensAoEstoque`, `missao1_naoCancelaDuasVezes`, `cancelaPedidoNovo` e `recusaCancelarPedidoJaCancelado` (`PedidoTest`) |
| A entrega segue a ordem, e pedido não pago não entra em preparo | Máquina de estados no domínio | `Pedido.avancarPara`, `StatusPedido`, `PedidoService.mudarStatus` | testes `missao3_entregaSegueAOrdemAteEntregue`, `missao3_naoPulaEtapa`, `missao3_pedidoNaoPagoNaoEntraEmPreparo`, `missao3_pedidoEmRotaNaoPodeSerCancelado` |
| Erros de regra e de dados respondem com o código HTTP certo | Controller sem regra; tratador central de erros (422 para regra de negócio, 404, 400) | `TratadorDeErros`, `RegraDeNegocioException`, `NaoEncontradoException` | testes `produtoInexistenteResponde404`, `pedidoSemItensResponde400`, `missao3_statusQueNaoExisteResponde400`, `missao1_cancelarPedidoInexistenteResponde404` |

## Como rodar a verificação

- Testes automáticos: `./mvnw test` na pasta `entregaja` (24 testes, nenhum ignorado).
- Demonstração do serviço de pagamento: ver o [README](../README.md#como-rodar).
