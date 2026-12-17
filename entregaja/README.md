# EntregaJá

Estudo de caso da disciplina de Desenvolvimento de Aplicações Multicamadas (IFPA, 2026.2, turma da tarde): um marketplace de bairro com entrega.

**Equipe 02:** Erick Andrew, Ícaro Farias, Ícaro Mac-culloch e Rodrigo Loureiro.

## Como rodar

O projeto tem dois sistemas, lado a lado no repositório. Os comandos abaixo partem da raiz do repositório (a pasta que contém `entregaja` e `pagamento-service`):

| Pasta | O que é | Porta |
|---|---|---|
| `entregaja` | Catálogo, carrinho, pedidos e entrega (este projeto) | 8080 |
| `pagamento-service` | Serviço de pagamento, separado do monólito | 8081 |

**Só o EntregaJá, com o pagamento simulado dentro dele:**

```
cd entregaja
./mvnw spring-boot:run        (Windows PowerShell ou CMD: .\mvnw spring-boot:run)
```

Depois abram http://localhost:8080.

**Com o serviço de pagamento separado** (dois terminais, subam o `pagamento-service` primeiro):

```
cd pagamento-service
./mvnw spring-boot:run
```

```
cd entregaja
./mvnw spring-boot:run -Dspring-boot.run.profiles=servicos
```

(No PowerShell: `.\mvnw spring-boot:run "-Dspring-boot.run.profiles=servicos"`.)

Testes: `./mvnw test` dentro da pasta `entregaja`. Eles usam o pagamento simulado.

Para ver o serviço de pagamento sozinho:

```
curl -X POST http://localhost:8081/cobrancas -H "Content-Type: application/json" -H "Idempotency-Key: teste-1" -d '{"valor": 50.00, "forma": "PIX"}'
```

Repetir o comando com a mesma chave devolve o mesmo `codigoAutorizacao`: a cobrança não é feita duas vezes.

## O que foi implementado

- **Catálogo** com busca e filtro por categoria.
- **Carrinho e fechamento de pedido**, com a baixa de estoque na mesma transação.
- **Missão 1 — cancelar pedido:** a regra fica em `Pedido.cancelar`, e os itens voltam ao estoque.
- **Missão 2 — pagamento sem cobrança duplicada:** chave de idempotência no cabeçalho `Idempotency-Key`.
- **Missão 3 — acompanhamento da entrega:** o status avança na ordem `PAGO`, `EM_PREPARO`, `EM_ROTA`, `ENTREGUE`.
- **Projeto Final, caminho A — serviço de pagamento separado:** o `pagamento-service` recebe as cobranças por REST. O `EntregaJá` o chama com timeout, e a falha do serviço não derruba o catálogo.

## Documentação

Tudo está na pasta [`docs/`](docs/), com um [índice](docs/README.md):

![Diagrama C4 de contêineres: visão geral](docs/c4-conteineres.png)

![Diagrama C4 de contêineres: pagamento fora do ar](docs/c4-conteineres-pagamento-fora.png)

- Diagramas C4 de contêineres: [visão geral](docs/c4-conteineres.png) e [com o serviço de pagamento fora do ar](docs/c4-conteineres-pagamento-fora.png)
- [ADR 0001 — Começar como monólito modular](docs/adr/0001-monolito-modular.md)
- [ADR 0002 — Módulos só se falam por interface](docs/adr/0002-modulos-se-falam-por-interface.md)
- [ADR 0003 — Separar o pagamento em um serviço próprio](docs/adr/0003-pagamento-em-servico-separado.md)
- [ADR 0004 — Idempotência do pagamento](docs/adr/0004-idempotencia-do-pagamento.md)
- [ADR 0005 — Estoque e pedido na mesma transação](docs/adr/0005-estoque-e-pedido-na-mesma-transacao.md)
- [Matriz de rastreabilidade](docs/rastreabilidade.md)

## Tecnologias

- `entregaja`: Java 17, Spring Boot 3.5 (Web, Data JPA, Validation), banco H2 em memória, Maven.
- `pagamento-service`: Spring Boot 4.2 (Web), Maven.

## Orientações da disciplina

O arquivo [`ROTEIRO.md`](ROTEIRO.md) explica como o código está organizado, o que a equipe tinha que fazer e como saber se estava certo.
