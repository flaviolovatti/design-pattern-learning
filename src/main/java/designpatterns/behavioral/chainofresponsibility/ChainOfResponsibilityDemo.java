package designpatterns.behavioral.chainofresponsibility;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.behavioral.chainofresponsibility.after.ApproveUpTo;
import designpatterns.behavioral.chainofresponsibility.after.Decision;
import designpatterns.behavioral.chainofresponsibility.after.Finance;
import designpatterns.behavioral.chainofresponsibility.after.RefundChain;
import designpatterns.behavioral.chainofresponsibility.after.RegionalManager;
import designpatterns.behavioral.chainofresponsibility.after.VipAutoApproval;
import designpatterns.behavioral.chainofresponsibility.before.RefundPolicy;
import designpatterns.behavioral.chainofresponsibility.modern.Refunds;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Demo do Chain of Responsibility com aprovação de reembolsos em 4 cenários.
 * Acompanhe a saída junto com docs/behavioral/18-chain-of-responsibility.html.
 */
public class ChainOfResponsibilityDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_pitfalls();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: uma cascata de ifs, a regra VIP no topo");
        RefundPolicy policy = new RefundPolicy();
        for (RefundRequest r : Requests.ALL) {
            RefundPolicy.Decision d = policy.decide(r);
            say("%s %-6s %-8s %12s  %-11s → %s", d.approved() ? "✓" : "✗", r.customer(), r.tier(), brl(r.amountCents()),
                    flags(r), d.by() + ": " + d.note());
        }
        say("💥 Diego tem a conta marcada pelo antifraude e recebeu %s automaticamente:", brl(Requests.DIEGO.amountCents()));
        say("   o if do VIP vem antes do if do antifraude. Hugo (não VIP) foi barrado, Diego (VIP) não.");
        say("   Nada no método diz que a ordem dos ifs é uma regra de negócio.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: um elo por regra, antifraude sempre na frente");
        RefundChain app = RefundChain.guarded(
                new VipAutoApproval(),
                new ApproveUpTo("automático", 10_000),
                new ApproveUpTo("atendente", 50_000),
                new ApproveUpTo("supervisor", 200_000),
                new Finance());
        say("RefundChain.guarded(...) põe um FraudGuard novo na frente: quem monta a corrente não escolhe essa posição.");
        for (RefundRequest r : Requests.ALL) print(r, app.process(r));
        say("Diego agora é recusado no primeiro elo. A regra VIP foi um arquivo novo (VipAutoApproval.java).");
        say("O caminho mostra por quais elos o pedido passou: o \"antes\" só dizia quem decidiu.");
    }

    static void scenario3_pitfalls() {
        title("Cenário 3 — Correntes por canal, e as armadilhas do next");
        section("O balcão da loja reaproveita os elos com outra configuração");
        RefundChain store = RefundChain.guarded(new ApproveUpTo("gerente da loja", 30_000), new ApproveUpTo("supervisor", 200_000), new RegionalManager());
        for (RefundRequest r : List.of(Requests.ANA, Requests.BRUNO, Requests.FABIO)) print(r, store.process(r));
        say("Mesmas classes, outra ordem e outros limites. Nenhum if novo, nenhuma cópia do método.");

        section("Armadilha 1: a mesma instância em duas correntes");
        ApproveUpTo sharedSupervisor = new ApproveUpTo("supervisor", 200_000);
        RefundChain app = RefundChain.guarded(new VipAutoApproval(), new ApproveUpTo("automático", 10_000),
                new ApproveUpTo("atendente", 50_000), sharedSupervisor, new Finance());
        say("Antes de montar a corrente do balcão, no app:");
        print(Requests.FABIO, app.process(Requests.FABIO));
        RefundChain.guarded(new ApproveUpTo("gerente da loja", 30_000), sharedSupervisor, new RegionalManager());
        say("Depois de montar o balcão com o mesmo objeto supervisor, no app:");
        print(Requests.FABIO, app.process(Requests.FABIO));
        say("💥 O pedido do app foi decidido pelo gerente regional do balcão: Fábio queria o dinheiro e recebeu vale-troca.");
        say("   Um objeto tem um next só; a segunda corrente sobrescreveu o da primeira. Elo com next não se compartilha.");

        section("Armadilha 2: a corrente sem um último elo que sempre decide");
        RefundChain noFinance = RefundChain.guarded(new ApproveUpTo("automático", 10_000), new ApproveUpTo("atendente", 50_000));
        print(Requests.ELISA, noFinance.process(Requests.ELISA));
        say("Sem um elo final, o pedido cai do fim da corrente. Aqui isso é uma decisão explícita (SEM_DECISAO),");
        say("e não um null que alguém vai tratar como \"aprovado\" ou esquecer numa fila.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: a corrente como lista imutável, a decisão como tipo selado");
        Refunds.Rule supervisor = Refunds.approveUpTo("supervisor", 200_000);
        Refunds.Chain app = Refunds.Chain.guarded(Refunds.approveUpTo("automático", 10_000), Refunds.approveUpTo("atendente", 50_000), supervisor, Refunds.FINANCE);
        Refunds.Chain withVip = app.insertBefore("automático", Refunds.VIP);
        Refunds.Chain store = Refunds.Chain.guarded(Refunds.approveUpTo("gerente da loja", 30_000), supervisor,
                new Refunds.Rule("gerente regional", r -> Optional.of(new Refunds.Decision.Approved("gerente regional", "como vale-troca"))));
        say("insertBefore(\"automático\", VIP) devolve uma corrente nova; a original continua sem a regra VIP.");
        for (RefundRequest r : List.of(Requests.CARLA, Requests.DIEGO, Requests.FABIO)) {
            say("%s, %s:", r.customer(), brl(r.amountCents()));
            say("  sem VIP: %s", String.join(" → ", app.process(r).path()));
            say("  com VIP: %s", String.join(" → ", withVip.process(r).path()));
            say("  cliente lê: %s", Refunds.customerMessage(withVip.process(r).decision()));
        }
        say("O mesmo supervisor está no app e no balcão, e Fábio no app continua no financeiro:");
        say("  app:    %s", String.join(" → ", withVip.process(Requests.FABIO).path()));
        say("  balcão: %s", String.join(" → ", store.process(Requests.FABIO).path()));
        say("Sem next, não há o que sobrescrever. E o switch de customerMessage é exaustivo sobre a decisão selada.");
    }

    private static String flags(RefundRequest r) {
        StringBuilder s = new StringBuilder();
        if (r.flagged()) s.append("fraude ");
        if (r.refundsLast30d() >= 3) s.append(r.refundsLast30d()).append("×30d ");
        if (!r.hasInvoice()) s.append("sem NF");
        return s.toString().trim();
    }

    private static void print(RefundRequest r, RefundChain.Result res) {
        Decision d = res.decision();
        String mark = switch (d.kind()) { case APROVADO -> "✓"; case RECUSADO -> "✗"; case SEM_DECISAO -> "?"; };
        say("%s %-6s %12s  %-11s %s", mark, r.customer(), brl(r.amountCents()), flags(r), String.join(" → ", res.path()));
        say("                                      %s: %s", d.by(), d.note());
    }
}
