# Caderno de Design Patterns

Design patterns implementados em Java puro, sem dependências. Cada exemplo tem:

- três versões do mesmo cenário, em subpacotes:
  - `before/`: o código sem o pattern, com o problema acontecendo;
  - `after/`: o pattern clássico (GoF; nos de arquitetura, Fowler e Evans);
  - `modern/`: a mesma ideia com Java atual (records, sealed, pattern matching, lambdas);
- uma **demo executável** (`XxxDemo.java`) que roda os cenários lado a lado e imprime o que acontece;
- uma **página em `docs/`** com simulador, diagramas de classe e de sequência, trade-offs, patterns vizinhos e perguntas de entrevista.

Abra [`docs/index.html`](docs/index.html) no navegador para ver o caderno completo.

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

Na IDE, abra a pasta como projeto Maven (pelo `pom.xml`) e rode o `main` de qualquer `XxxDemo`.

## Exemplos

| #  | Pattern   | Grupo          | Cenário                       | Código                    | Página |
|----|-----------|----------------|-------------------------------|---------------------------|--------|
| 01 | Strategy  | Comportamental | Cálculo de frete              | `behavioral/strategy`     | [docs](docs/behavioral/01-strategy.html) |
| 02 | Observer  | Comportamental | Pedido pago e seus efeitos    | `behavioral/observer`     | [docs](docs/behavioral/02-observer.html) |
| 03 | Decorator | Estrutural     | Cliente de câmbio com camadas | `structural/decorator`    | [docs](docs/structural/03-decorator.html) |
| 04 | Command   | Comportamental | Editor de texto com undo/redo | `behavioral/command`      | [docs](docs/behavioral/04-command.html) |
| 05 | State     | Comportamental | Ciclo de vida do pedido       | `behavioral/state`        | [docs](docs/behavioral/05-state.html) |
| 06 | Factory Method   | Criacional | Notificações por canal       | `creational/factorymethod`   | [docs](docs/creational/06-factory-method.html) |
| 07 | Abstract Factory | Criacional | Infra de nuvem (AWS, GCP, local) | `creational/abstractfactory` | [docs](docs/creational/07-abstract-factory.html) |
| 08 | Builder          | Criacional | Requisição HTTP              | `creational/builder`         | [docs](docs/creational/08-builder.html) |
| 09 | Prototype        | Criacional | Modelos de proposta comercial | `creational/prototype`      | [docs](docs/creational/09-prototype.html) |
| 10 | Singleton        | Criacional | Configuração e gerador de ids | `creational/singleton`      | [docs](docs/creational/10-singleton.html) |
| 11 | Adapter          | Estrutural | Gateways de pagamento        | `structural/adapter`         | [docs](docs/structural/11-adapter.html) |
| 12 | Proxy            | Estrutural | Catálogo remoto              | `structural/proxy`           | [docs](docs/structural/12-proxy.html) |
| 13 | Composite        | Estrutural | Kits de produtos no carrinho | `structural/composite`       | [docs](docs/structural/13-composite.html) |
| 14 | Facade           | Estrutural | Checkout com cinco subsistemas | `structural/facade`        | [docs](docs/structural/14-facade.html) |
| 15 | Bridge           | Estrutural | Relatórios × formatos        | `structural/bridge`          | [docs](docs/structural/15-bridge.html) |
| 16 | Flyweight        | Estrutural | Marcadores de entrega no mapa | `structural/flyweight`      | [docs](docs/structural/16-flyweight.html) |
| 17 | Template Method  | Comportamental | Importação de catálogo de fornecedores | `behavioral/templatemethod` | [docs](docs/behavioral/17-template-method.html) |
| 18 | Chain of Responsibility | Comportamental | Aprovação de reembolsos por alçada | `behavioral/chainofresponsibility` | [docs](docs/behavioral/18-chain-of-responsibility.html) |
| 19 | Memento          | Comportamental | Versões de uma cotação B2B | `behavioral/memento` | [docs](docs/behavioral/19-memento.html) |
| 20 | Iterator         | Comportamental | API de pedidos paginada | `behavioral/iterator` | [docs](docs/behavioral/20-iterator.html) |
| 21 | Mediator         | Comportamental | Tela de checkout com campos interdependentes | `behavioral/mediator` | [docs](docs/behavioral/21-mediator.html) |
| 22 | Visitor          | Comportamental | Imposto, caixa e e-mail sobre os itens de um pedido | `behavioral/visitor` | [docs](docs/behavioral/22-visitor.html) |
| 23 | Interpreter      | Comportamental | Regras de promoção escritas pelo marketing | `behavioral/interpreter` | [docs](docs/behavioral/23-interpreter.html) |
| 24 | Repository       | Arquitetura    | Histórico de pedidos de uma loja | `architecture/repository` | [docs](docs/architecture/24-repository.html) |
| 25 | Specification    | Arquitetura    | Política de devolução da loja | `architecture/specification` | [docs](docs/architecture/25-specification.html) |
| 26 | Ports & Adapters | Arquitetura    | Checkout da loja e troca de gateway | `architecture/ports` | [docs](docs/architecture/26-ports-and-adapters.html) |

## Estrutura

```
src/main/java/designpatterns/
├── Launcher.java                 ponto de entrada único (número ou id)
├── common/Console.java           helpers de saída compartilhados
├── behavioral/<pattern>/{before,after,modern}/ + XxxDemo.java
├── structural/<pattern>/{before,after,modern}/ + XxxDemo.java
├── creational/<pattern>/{before,after,modern}/ + XxxDemo.java
└── architecture/<pattern>/{before,after,modern}/ + XxxDemo.java
docs/
├── index.html
├── behavioral/NN-<pattern>.html
├── structural/NN-<pattern>.html
├── creational/NN-<pattern>.html
└── architecture/NN-<pattern>.html
```

Para adicionar um exemplo: crie o pacote com os três subpacotes e a `XxxDemo`, registre uma linha em `Launcher.EXAMPLES`, crie a página em `docs/` e adicione a entrada em `docs/index.html` e nesta tabela.
