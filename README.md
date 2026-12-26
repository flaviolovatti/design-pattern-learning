# Caderno de Design Patterns

Este é um de seis cadernos de estudo. A [Trilha dos cadernos](https://flaviolovatti.github.io/) diz por onde começar e onde um continua o outro.

Design patterns implementados em Java puro, sem dependências. Cada exemplo tem:

- três versões do mesmo cenário, em subpacotes:
  - `before/`: o código sem o pattern, com o problema acontecendo;
  - `after/`: o pattern clássico (GoF; nos de arquitetura, Fowler e Evans; nos princípios, o princípio aplicado);
  - `modern/`: a mesma ideia com Java atual (records, sealed, pattern matching, lambdas);
- uma **demo executável** (`XxxDemo.java`) que roda os cenários lado a lado e imprime o que acontece;
- uma **página em `docs/`** com simulador, diagramas de classe e de sequência, trade-offs, patterns vizinhos e perguntas de entrevista.

Veja o [caderno publicado](https://flaviolovatti.github.io/design-pattern-learning/) ou, localmente, abra `docs/index.html` no navegador.

## Onde cada tema mora

Este caderno é um de seis, e cada um tem o seu recorte:

- **design-pattern-learning** (este caderno): padrões dentro de um processo, isto é, como organizar classes e objetos (GoF, padrões de aplicação do Fowler, princípios, idiomas, concorrência local, cliente de API e UI).
- [**software-architecture-learning**](https://github.com/flaviolovatti/software-architecture-learning): decisões e estrutura de um sistema e dos times (estilos, DDD, migração, testes, registros de decisão e conectividade bancária).
- [**system-design-learning**](https://github.com/flaviolovatti/system-design-learning): o que acontece entre várias máquinas e em escala (dados, consistência, tráfego, observabilidade e estudos de caso).
- [**api-design-learning**](https://github.com/flaviolovatti/api-design-learning): o contrato de uma API visto de fora (recursos, formatos, semântica HTTP, gRPC e GraphQL, erros e evolução).
- [**security-learning**](https://github.com/flaviolovatti/security-learning): o que pode dar errado de propósito (identidade e tokens, identidade de workload, chaves e segredos, ameaças e cadeia de suprimentos).
- [**modern-java-learning**](https://github.com/flaviolovatti/modern-java-learning): o que a JVM faz por baixo do código (threads, medição, coleta de lixo, startup e acesso nativo).

Quando um tema aparece em mais de um caderno, ele tem uma casa, onde recebe o tratamento completo. Nos outros fica uma seção curta, com link para a casa. Os vizinhos de cada exemplo, inclusive os de outros cadernos, estão na seção *Vizinhos* de cada página.

## Como rodar

Requer JDK 21 ou mais recente. Não é preciso instalar o Maven: o wrapper (`./mvnw`) baixa a versão certa na primeira execução.

```bash
./mvnw -q compile exec:java                          # lista os exemplos
./mvnw -q compile exec:java -Dexec.args=3            # roda pelo número
./mvnw -q compile exec:java -Dexec.args=decorator    # ou pelo id
```

Ou gere o jar uma vez e rode direto:

```bash
./mvnw -q package
java -jar target/design-pattern-learning-1.0-SNAPSHOT.jar state
```

Na IDE, abra a pasta como projeto Maven (pelo `pom.xml`) e rode o `main` de qualquer `XxxDemo`. A saída das demos é em UTF-8; se os acentos saírem quebrados no terminal, rode com `-Dstdout.encoding=UTF-8`.

## Conferindo as páginas

As páginas são HTML estático, e os trechos de código e as saídas que elas mostram são cópias. Um script confere que elas continuam em dia com o código e entre si (Launcher, navegação, índice, README, links, regiões de código e saídas das demos):

```bash
python3 scripts/check_docs.py              # conferências estáticas
python3 scripts/check_docs.py --run        # também compila e compara as saídas mostradas com as das demos
python3 scripts/check_docs.py --siblings   # também os links para os outros cinco cadernos, clonados ao lado
scripts/run_all.sh                         # roda todas as demos e falha se alguma der erro
```

O GitHub Actions (`.github/workflows/check.yml`) roda, a cada push, o `run_all.sh` e o `check_docs.py --run`. O `--siblings` precisa dos outros cadernos clonados ao lado e fica para rodar localmente.

## Exemplos

| # | Exemplo | Grupo | Cenário | Código | Página |
|---|---|---|---|---|---|
| 01 | Strategy | Comportamental | Cálculo de frete | `behavioral/strategy` | [página](docs/behavioral/01-strategy.html) |
| 02 | Observer | Comportamental | Pedido pago e seus efeitos | `behavioral/observer` | [página](docs/behavioral/02-observer.html) |
| 03 | Decorator | Estrutural | Cliente de câmbio com camadas | `structural/decorator` | [página](docs/structural/03-decorator.html) |
| 04 | Command | Comportamental | Editor de texto com undo/redo | `behavioral/command` | [página](docs/behavioral/04-command.html) |
| 05 | State | Comportamental | Ciclo de vida do pedido | `behavioral/state` | [página](docs/behavioral/05-state.html) |
| 06 | Factory Method | Criacional | Notificações por canal | `creational/factorymethod` | [página](docs/creational/06-factory-method.html) |
| 07 | Abstract Factory | Criacional | Infra de nuvem (AWS, GCP, local) | `creational/abstractfactory` | [página](docs/creational/07-abstract-factory.html) |
| 08 | Builder | Criacional | Requisição HTTP | `creational/builder` | [página](docs/creational/08-builder.html) |
| 09 | Prototype | Criacional | Modelos de proposta comercial | `creational/prototype` | [página](docs/creational/09-prototype.html) |
| 10 | Singleton | Criacional | Configuração e gerador de ids | `creational/singleton` | [página](docs/creational/10-singleton.html) |
| 11 | Adapter | Estrutural | Gateways de pagamento | `structural/adapter` | [página](docs/structural/11-adapter.html) |
| 12 | Proxy | Estrutural | Catálogo remoto | `structural/proxy` | [página](docs/structural/12-proxy.html) |
| 13 | Composite | Estrutural | Kits de produtos no carrinho | `structural/composite` | [página](docs/structural/13-composite.html) |
| 14 | Facade | Estrutural | Checkout com cinco subsistemas | `structural/facade` | [página](docs/structural/14-facade.html) |
| 15 | Bridge | Estrutural | Relatórios × formatos | `structural/bridge` | [página](docs/structural/15-bridge.html) |
| 16 | Flyweight | Estrutural | Marcadores de entrega no mapa | `structural/flyweight` | [página](docs/structural/16-flyweight.html) |
| 17 | Template Method | Comportamental | Importação de catálogo de fornecedores | `behavioral/templatemethod` | [página](docs/behavioral/17-template-method.html) |
| 18 | Chain of Responsibility | Comportamental | Aprovação de reembolsos por alçada | `behavioral/chainofresponsibility` | [página](docs/behavioral/18-chain-of-responsibility.html) |
| 19 | Memento | Comportamental | Versões de uma cotação B2B | `behavioral/memento` | [página](docs/behavioral/19-memento.html) |
| 20 | Iterator | Comportamental | API de pedidos paginada | `behavioral/iterator` | [página](docs/behavioral/20-iterator.html) |
| 21 | Mediator | Comportamental | Tela de checkout com campos interdependentes | `behavioral/mediator` | [página](docs/behavioral/21-mediator.html) |
| 22 | Visitor | Comportamental | Imposto, caixa e e-mail sobre os itens de um pedido | `behavioral/visitor` | [página](docs/behavioral/22-visitor.html) |
| 23 | Interpreter | Comportamental | Regras de promoção escritas pelo marketing | `behavioral/interpreter` | [página](docs/behavioral/23-interpreter.html) |
| 24 | Repository | Arquitetura | Histórico de pedidos de uma loja | `architecture/repository` | [página](docs/architecture/24-repository.html) |
| 25 | Specification | Arquitetura | Política de devolução da loja | `architecture/specification` | [página](docs/architecture/25-specification.html) |
| 26 | Ports & Adapters | Arquitetura | Checkout da loja e troca de gateway | `architecture/ports` | [página](docs/architecture/26-ports-and-adapters.html) |
| 27 | Data Mapper | Arquitetura | Catálogo de produtos e migração de esquema | `architecture/datamapper` | [página](docs/architecture/27-data-mapper.html) |
| 28 | Identity Map | Arquitetura | Cliente carregada três vezes no checkout | `architecture/identitymap` | [página](docs/architecture/28-identity-map.html) |
| 29 | Unit of Work | Arquitetura | Fechamento de pedido em quatro tabelas | `architecture/unitofwork` | [página](docs/architecture/29-unit-of-work.html) |
| 30 | Service Layer | Arquitetura | Cancelamento de pedido por app, job e atendimento | `architecture/servicelayer` | [página](docs/architecture/30-service-layer.html) |
| 31 | DTO | Arquitetura | API de pedidos consumida pelo app | `architecture/dto` | [página](docs/architecture/31-dto.html) |
| 32 | Pipes and Filters | Arquitetura | Importação do arquivo de pedidos de um marketplace | `architecture/pipes` | [página](docs/architecture/32-pipes-and-filters.html) |
| 33 | Single Responsibility (SRP) | Princípios | Fechamento de pedidos com três equipes no mesmo arquivo | `principles/srp` | [página](docs/principles/33-srp.html) |
| 34 | Open/Closed (OCP) | Princípios | Motor de descontos do checkout na Black Friday | `principles/ocp` | [página](docs/principles/34-ocp.html) |
| 35 | Liskov Substitution (LSP) | Princípios | Carrinho com e-book, vale-presente e pré-venda | `principles/lsp` | [página](docs/principles/35-lsp.html) |
| 36 | Interface Segregation (ISP) | Princípios | Integrações da loja com marketplaces | `principles/isp` | [página](docs/principles/36-isp.html) |
| 37 | Dependency Inversion (DIP) | Princípios | Regra de prazo e frete do checkout | `principles/dip` | [página](docs/principles/37-dip.html) |
| 38 | Value Object | Moderno | Dinheiro, CEP e quantidade no checkout | `idioms/valueobject` | [página](docs/idioms/38-value-object.html) |
| 39 | Null Object | Moderno | Checkout com cupom, visitante e fidelidade opcionais | `idioms/nullobject` | [página](docs/idioms/39-null-object.html) |
| 40 | Result (Either) | Moderno | Finalização de compra com erros esperados | `idioms/result` | [página](docs/idioms/40-result.html) |
| 41 | Domain Events | Arquitetura | Pedido pago e seus efeitos por três canais | `architecture/domainevents` | [página](docs/architecture/41-domain-events.html) |
| 42 | Transactional Outbox | Arquitetura | Pedido pago avisando o estoque pelo broker | `architecture/outbox` | [página](docs/architecture/42-outbox.html) |
| 43 | Anti-Corruption Layer | Arquitetura | Tradutor na fronteira com um ERP legado | `architecture/acl` | [página](docs/architecture/43-anti-corruption-layer.html) |
| 44 | Producer-Consumer | Concorrência | Trabalhos assíncronos do checkout na Black Friday | `concurrency/producerconsumer` | [página](docs/concurrency/44-producer-consumer.html) |
| 45 | Future e CompletableFuture | Concorrência | Página de produto com quatro serviços em paralelo | `concurrency/futures` | [página](docs/concurrency/45-completable-future.html) |
| 46 | Imutabilidade, confinamento e locks | Concorrência | Estoque, tabela de preços e depósitos na Black Friday | `concurrency/immutability` | [página](docs/concurrency/46-immutability.html) |
| 47 | Execute Around e Fluent Interface | Moderno | Pool de conexões, transação e relatório fluente | `idioms/executearound` | [página](docs/idioms/47-execute-around.html) |
| 48 | Aggregate | Arquitetura | Pedido com invariantes protegidas pela raiz | `architecture/aggregate` | [página](docs/architecture/48-aggregate.html) |
| 49 | Optimistic Offline Lock | Arquitetura | Dois editores no mesmo produto do back-office | `architecture/optimisticlock` | [página](docs/architecture/49-optimistic-offline-lock.html) |
| 50 | Tolerant Reader e evolução de API | API e SDK | SDK de cobranças diante de três versões da resposta da API | `api/tolerant` | [página](docs/api/50-tolerant-reader.html) |
| 51 | Retry com backoff, jitter e idempotência | API e SDK | SDK de cobranças diante de um servidor instável | `api/retry` | [página](docs/api/51-retry-backoff.html) |
| 52 | Parser combinators | Linguagens e DSL | Filtros de pedidos escritos como texto: valor > 100 and (pais = BR or tipo = FISICO) | `dsl/combinators` | [página](docs/dsl/52-parser-combinators.html) |
| 53 | Content-Based Router | Integração (EIP) | Pedidos de uma loja roteados para logística, licenças e cobrança | `integration/router` | [página](docs/integration/53-content-based-router.html) |
| 54 | Splitter e Aggregator | Integração (EIP) | Cotar o prazo de um pedido com itens de quatro fornecedores | `integration/splitter` | [página](docs/integration/54-splitter-aggregator.html) |
| 55 | Tipos algébricos (sealed, records e switch) | Moderno | Taxas por meio de pagamento: Pix, cartão, boleto e carteira | `idioms/adt` | [página](docs/idioms/55-algebraic-data-types.html) |
| 56 | MVP e MVVM | UI | Carrinho de compras com tela principal e mini-carrinho no cabeçalho | `ui/mvvm` | [página](docs/ui/56-mvvm.html) |
| 57 | Store e reducer (Flux e Redux) | UI | Lista de tarefas com adicionar, concluir, remover, desfazer e refazer | `ui/store` | [página](docs/ui/57-store-reducer.html) |

## Estrutura

```
src/main/java/designpatterns/
├── Launcher.java                 ponto de entrada único (número ou id)
├── common/Console.java           helpers de saída compartilhados
├── behavioral/<pattern>/{before,after,modern}/ + XxxDemo.java
├── structural/<pattern>/{before,after,modern}/ + XxxDemo.java
├── creational/<pattern>/{before,after,modern}/ + XxxDemo.java
├── architecture/<pattern>/{before,after,modern}/ + XxxDemo.java
├── principles/<princípio>/{before,after,modern}/ + XxxDemo.java
├── idioms/<pattern>/{before,after,modern}/ + XxxDemo.java   (grupo "Modernos")
├── concurrency/<pattern>/{before,after,modern}/ + XxxDemo.java
├── api/<pattern>/{before,after,modern}/ + XxxDemo.java
├── dsl/<pattern>/{before,after,modern}/ + XxxDemo.java
├── integration/<pattern>/{before,after,modern}/ + XxxDemo.java
└── ui/<pattern>/{before,after,modern}/ + XxxDemo.java
docs/
├── index.html
├── behavioral/NN-<pattern>.html
├── structural/NN-<pattern>.html
├── creational/NN-<pattern>.html
├── architecture/NN-<pattern>.html
├── principles/NN-<princípio>.html
├── idioms/NN-<pattern>.html
├── concurrency/NN-<pattern>.html
├── api/NN-<pattern>.html
├── dsl/NN-<pattern>.html
├── integration/NN-<pattern>.html
└── ui/NN-<pattern>.html
```

Para adicionar um exemplo: crie o pacote com a `XxxDemo` e os subpacotes `before/`, `after/` e `modern/`, registre uma linha em `Launcher.EXAMPLES`, crie a página em `docs/`, adicione a entrada em `docs/index.html` e a linha na tabela acima, e rode `python3 scripts/check_docs.py --run` antes do commit.
