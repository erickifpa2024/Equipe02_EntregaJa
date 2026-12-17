# Documentação do EntregaJá — Equipe 02

Integrantes: Erick Andrew, Ícaro Farias, Ícaro Mac-culloch e Rodrigo Loureiro.

## O que a Parte 9 pede e onde está

| Item | Arquivo |
|---|---|
| `README.md` atualizado (equipe, como rodar, o que foi implementado) | [`../README.md`](../README.md) e [`../../README.md`](../../README.md) |
| Diagrama C4 de contêineres: visão geral | [`c4-conteineres.png`](c4-conteineres.png) |
| Diagrama C4 de contêineres: pagamento fora do ar | [`c4-conteineres-pagamento-fora.png`](c4-conteineres-pagamento-fora.png) |
| Três ADRs da equipe | [`adr/0003`](adr/0003-pagamento-em-servico-separado.md), [`adr/0004`](adr/0004-idempotencia-do-pagamento.md) e [`adr/0005`](adr/0005-estoque-e-pedido-na-mesma-transacao.md) |
| Matriz de rastreabilidade (7 linhas) | [`rastreabilidade.md`](rastreabilidade.md) |

As ADRs [0001](adr/0001-monolito-modular.md) e [0002](adr/0002-modulos-se-falam-por-interface.md) vieram prontas com o projeto e são a base das três da equipe.

## Diagramas

![Visão geral](c4-conteineres.png)

![Pagamento fora do ar](c4-conteineres-pagamento-fora.png)

## Decisões, em uma linha cada

- **0003:** o pagamento é um serviço separado, chamado por REST com timeout. Se cair, o catálogo continua.
- **0004:** a chave de idempotência fica no pedido e no serviço, para o reenvio depois de um timeout não cobrar duas vezes.
- **0005:** estoque e pedido ficam na mesma transação, por isso o catálogo continua no monólito.
