# ADR 0003 — Separar o pagamento em um serviço próprio

**Situação:** aceita
**Data:** 17/12/2026
**Equipe:** Equipe 02 — Erick Andrew, Ícaro Farias, Ícaro Mac-culloch e Rodrigo Loureiro

## Contexto

O pagamento é a parte do EntregaJá que conversa com um sistema de fora (a operadora de cobrança). É a que mais tem chance de ficar lenta ou de falhar, e não pode derrubar o catálogo, que é a parte mais acessada, nem impedir o cliente de fechar pedidos.

Desde o começo o `PedidoService` só conhece o pagamento pela interface `GatewayPagamento` (ADR 0002), então a troca de implementação já estava preparada. O Projeto Final pede que a equipe decida se o pagamento sai do monólito.

## Decisão

O pagamento virou um serviço Spring Boot próprio, o `pagamento-service` (porta 8081, rota `POST /cobrancas`). O EntregaJá chama o serviço por REST pela classe `GatewayPagamentoHttp`, que só é usada quando a aplicação sobe com o perfil `servicos`. A chamada espera no máximo 2 s para conectar e 3 s pela resposta. Se o serviço não responder, o resultado vira "pagamento recusado: serviço indisponível", e o `PedidoService` responde 422 sem alterar o pedido.

## Alternativas consideradas

- **Manter o pagamento dentro do monólito.** É o mais simples: não há rede entre os dois lados. Mas, quando o gateway real for lento ou cair, a lentidão acontece dentro do mesmo processo que atende o catálogo. Não tem como escalar, trocar ou reiniciar o pagamento sem reiniciar tudo.
- **Separar também o catálogo, com um banco por serviço.** Daria escalabilidade independente à parte mais lida. Mas quebraria a transação que baixa o estoque junto com o pedido (ver ADR 0005) e exigiria consistência eventual entre os dois. Para o tamanho atual do sistema, o custo não compensa.
- **Comunicação assíncrona, com fila de mensagens.** Isolaria ainda mais as falhas. Mas o cliente precisa saber na hora se o pagamento passou, e a equipe teria que operar um broker que o sistema ainda não tem.

## Consequências

- **Ganho:** se o serviço de pagamento cair, o catálogo e o fechamento de pedidos continuam funcionando. Só o pagamento recusa, com uma mensagem clara.
- **Ganho:** o `PedidoService` não mudou. Entrou só uma nova implementação de `GatewayPagamento`, escolhida pelo perfil.
- **Ganho:** o pagamento pode ser reiniciado, trocado ou escalado sozinho.
- **Custo:** agora há uma rede entre os dois lados: latência, timeouts e falhas parciais. É preciso subir e acompanhar dois sistemas, e eles usam versões diferentes do Spring Boot (3.5 e 4.2).
- **Custo:** o `PedidoService.pagar` é transacional e chama o serviço dentro da transação, então a conexão com o banco fica ocupada durante a chamada, por até 5 s no pior caso (2 s + 3 s).
- **Custo:** o serviço não tem autenticação. Quem alcançar a porta 8081 consegue pedir uma cobrança.
- **Como verificar:** (1) com o serviço rodando sozinho, `curl` na rota `/cobrancas` aprova PIX e CARTAO e recusa BOLETO. (2) Com os dois sistemas no ar, pagar um pedido pela tela. (3) Derrubar o `pagamento-service` com `Ctrl+C`: o catálogo e a criação de pedidos seguem funcionando, e o pagamento responde 422 com a mensagem de serviço indisponível. O pedido continua `AGUARDANDO_PAGAMENTO` e pode ser pago quando o serviço voltar. (4) Sem o perfil `servicos`, `.\mvnw test` continua com `BUILD SUCCESS`, usando o gateway simulado.
