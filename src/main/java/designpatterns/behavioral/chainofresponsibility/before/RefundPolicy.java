package designpatterns.behavioral.chainofresponsibility.before;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

/**
 * ANTES: todas as regras de reembolso numa cascata de ifs, em que a ordem é a regra mais importante
 * e a menos visível.
 *
 * <p>A regra VIP chegou por último e foi colocada no topo, "para ter prioridade". Ninguém percebeu que
 * ela passou a vir antes do antifraude: uma conta VIP marcada por fraude recebe reembolso automático.
 * Os outros problemas aparecem com o tempo:
 * <ul>
 *   <li>toda mudança de limite ou regra nova edita este método, que todo mundo usa;</li>
 *   <li>o balcão da loja tem outros limites, e a saída natural é copiar o método inteiro;</li>
 *   <li>não dá para testar a regra do supervisor sem passar por todas as de cima;</li>
 *   <li>a decisão não diz por quais regras o pedido passou antes de ser decidido.</li>
 * </ul>
 */
public class RefundPolicy {

    public record Decision(boolean approved, String by, String note) {
    }

    public Decision decide(RefundRequest r) {
        // Regra nova (VIP), colocada no topo "para ter prioridade".
        if (r.tier() == RefundRequest.Tier.VIP && r.amountCents() <= 100_000) {
            return new Decision(true, "VIP automático", "cliente VIP até R$ 1.000,00");
        }
        if (r.flagged()) {
            return new Decision(false, "antifraude", "conta marcada pelo antifraude");
        }
        if (r.refundsLast30d() >= 3) {
            return new Decision(false, "antifraude", r.refundsLast30d() + " reembolsos em 30 dias");
        }
        if (r.amountCents() <= 10_000) {
            return new Decision(true, "automático", "até R$ 100,00");
        }
        if (r.amountCents() <= 50_000) {
            return new Decision(true, "atendente", "até R$ 500,00");
        }
        if (r.amountCents() <= 200_000) {
            return new Decision(true, "supervisor", "até R$ 2.000,00");
        }
        if (!r.hasInvoice()) {
            return new Decision(false, "financeiro", "acima de R$ 2.000,00 sem nota fiscal");
        }
        return new Decision(true, "financeiro", "com nota fiscal");
    }
}
