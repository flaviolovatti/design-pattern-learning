package designpatterns.behavioral.chainofresponsibility.modern;

import static designpatterns.common.Console.brl;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * MODERNO: a corrente como uma lista imutável de regras, e a decisão como tipo selado.
 *
 * <p>Sem {@code next}: cada regra é uma função {@code pedido → Optional<decisão>} e a corrente é a lista.
 * A mesma regra pode estar em várias correntes sem risco, porque nenhuma guarda referência para a seguinte.
 * Inserir, trocar ou remover um elo é uma operação de lista que devolve uma corrente nova.
 */
public final class Refunds {

    private Refunds() {
    }

    public sealed interface Decision {
        record Approved(String by, String note) implements Decision { }
        record Rejected(String by, String reason) implements Decision { }
        record Unhandled() implements Decision { }
    }

    /** Um elo com nome, para o histórico e para mensagens de erro. */
    public record Rule(String name, Function<RefundRequest, Optional<Decision>> decide) {
    }

    public record Result(Decision decision, List<String> path) {
        public Result {
            path = List.copyOf(path);
        }
    }

    /** A corrente. {@code guard} roda sempre primeiro e não faz parte da lista que se configura. */
    public record Chain(Rule guard, List<Rule> rules) {

        public Chain {
            rules = List.copyOf(rules);
        }

        public static Chain guarded(Rule... rules) {
            return new Chain(FRAUD, List.of(rules));
        }

        /** Uma corrente nova com {@code rule} antes do elo chamado {@code before}. Esta não muda. */
        public Chain insertBefore(String before, Rule rule) {
            List<Rule> copy = new ArrayList<>(rules);
            int i = copy.stream().map(Rule::name).toList().indexOf(before);
            if (i < 0) throw new IllegalArgumentException("não há elo chamado " + before);
            copy.add(i, rule);
            return new Chain(guard, copy);
        }

        public Result process(RefundRequest r) {
            List<String> path = new ArrayList<>();
            List<Rule> all = new ArrayList<>(rules.size() + 1);
            all.add(guard);
            all.addAll(rules);
            for (Rule rule : all) {
                path.add(rule.name());
                Optional<Decision> d = rule.decide().apply(r);
                if (d.isPresent()) return new Result(d.get(), path);
            }
            return new Result(new Decision.Unhandled(), path);
        }
    }

    public static final Rule FRAUD = new Rule("antifraude", r ->
            r.flagged() ? Optional.of(new Decision.Rejected("antifraude", "conta marcada pelo antifraude"))
            : r.refundsLast30d() >= 3 ? Optional.of(new Decision.Rejected("antifraude", r.refundsLast30d() + " reembolsos em 30 dias"))
            : Optional.empty());

    public static Rule approveUpTo(String name, long limitCents) {
        return new Rule(name, r -> r.amountCents() <= limitCents
                ? Optional.of(new Decision.Approved(name, "até " + brl(limitCents)))
                : Optional.empty());
    }

    public static final Rule VIP = new Rule("VIP automático", r ->
            r.tier() == RefundRequest.Tier.VIP && r.amountCents() <= 100_000
                    ? Optional.of(new Decision.Approved("VIP automático", "cliente VIP até R$ 1.000,00"))
                    : Optional.empty());

    public static final Rule FINANCE = new Rule("financeiro", r -> Optional.of(r.hasInvoice()
            ? new Decision.Approved("financeiro", "com nota fiscal")
            : new Decision.Rejected("financeiro", "acima de R$ 2.000,00 sem nota fiscal")));

    /** O que o cliente lê no app. O switch é exaustivo: um tipo de decisão novo não compila sem mensagem. */
    public static String customerMessage(Decision d) {
        return switch (d) {
            case Decision.Approved(String by, String note) -> "Reembolso aprovado (" + by + "). O valor volta em até 5 dias úteis.";
            case Decision.Rejected(String by, String reason) -> "Não foi possível aprovar: " + reason + ".";
            case Decision.Unhandled u -> "Seu pedido está em análise manual.";
        };
    }
}
