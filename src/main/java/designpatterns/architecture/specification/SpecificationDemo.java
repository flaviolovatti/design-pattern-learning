package designpatterns.architecture.specification;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.architecture.specification.after.OrderRepository;
import designpatterns.architecture.specification.after.OrderSpecs;
import designpatterns.architecture.specification.after.ReturnPolicy;
import designpatterns.architecture.specification.before.OrderPage;
import designpatterns.architecture.specification.before.ReminderJob;
import designpatterns.architecture.specification.before.ReturnApi;
import designpatterns.architecture.specification.modern.ReturnRules;
import designpatterns.architecture.specification.modern.Specs;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;

/**
 * Demo do Specification com a política de devolução em 4 cenários.
 * Acompanhe a saída junto com docs/architecture/25-specification.html.
 */
public class SpecificationDemo {

    static final LocalDate TODAY = Sample.TODAY;

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_ruleChange();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: a mesma regra escrita três vezes");
        OrderPage page = new OrderPage();
        ReturnApi api = new ReturnApi();
        List<Order> reminded = new ReminderJob().recipients(Sample.ORDERS, TODAY);
        say("hoje: %s", TODAY);
        header();
        for (Order o : Sample.ORDERS) {
            boolean b = page.showReturnButton(o, TODAY);
            boolean a = api.accept(o, TODAY);
            boolean r = reminded.contains(o);
            row(o, mark(b, b != a), mark(a, false), mark(r, r && !a));
        }
        section("O que deu errado");
        say("💥 O-1, O-3 e O-7: a API aceita, mas a tela não mostra o botão. A tela conta 7 dias da compra");
        say("   (o fone chegou há 5 dias, mas foi comprado há 12) e não conhece a garantia por defeito.");
        say("💥 O-2: o job manda \"seu prazo termina amanhã\" para uma caneca personalizada, que não tem arrependimento.");
        say("   O Bruno tenta devolver e a API responde: \"%s\".", api.refusal(Sample.ORDERS.get(1)));
        say("Três times, três leituras da mesma política, e nenhum lugar que diga qual é a certa.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: a regra como especificação, usada pelos três");
        ReturnPolicy policy = new ReturnPolicy(TODAY, false);
        OrderRepository repo = new OrderRepository(Sample.ORDERS);
        List<Order> reminded = repo.matching(policy.lastDayReminder());
        say("elegível = %s", policy.eligible().describe());
        header();
        for (Order o : Sample.ORDERS) {
            boolean e = policy.eligible().isSatisfiedBy(o);
            row(o, mark(e, false), mark(e, false), mark(reminded.contains(o), false));
        }
        section("A recusa explicada ao cliente");
        for (Order o : Sample.ORDERS) {
            List<String> unmet = policy.eligible().unmet(o);
            if (!unmet.isEmpty()) {
                say("%s %-22s falta → %s", o.id(), o.product(), String.join(" · ", unmet));
            }
        }
        section("O lembrete é a mesma regra, composta");
        say("lembrete = arrependimento e entregue há exatamente 6 dias → %s",
                reminded.stream().map(Order::id).toList());
        say("repo.matching(spec) leu %d linhas: esta implementação filtra em memória, a tabela inteira.", repo.rowsRead());
    }

    static void scenario3_ruleChange() {
        title("Cenário 3 — A política muda: VIP passa a ter 30 dias de arrependimento");
        section("Antes: o time atualizou a API; a tela e o job ficaram para depois");
        ReturnApi api = new ReturnApi();
        BiPredicate<Order, LocalDate> apiV2 = (o, t) -> api.accept(o, t)
                || (o.vip() && !o.personalized() && o.status() == Order.Status.ENTREGUE && o.daysSinceDelivery(t) <= 30);
        Order fabio = Sample.ORDERS.get(5);
        boolean page = new OrderPage().showReturnButton(fabio, TODAY);
        say("O-6 Fábio (VIP, entregue há %d dias): tela %s · API %s  💥",
                fabio.daysSinceDelivery(TODAY), page ? "mostra" : "não mostra", apiV2.test(fabio, TODAY) ? "aceita" : "recusa");
        say("A regra nova existe num lugar, e o cliente VIP não vê o botão para usá-la.");

        section("Depois: uma linha em ReturnPolicy.withdrawal()");
        say("window = deliveredWithin(7).or(vip().and(deliveredWithin(30)))");
        ReturnPolicy policy = new ReturnPolicy(TODAY, true);
        say("O-6 Fábio: elegível %s · tela, API e job leem a mesma especificação",
                policy.eligible().isSatisfiedBy(fabio) ? "sim" : "não");
        List<String> changed = Sample.ORDERS.stream()
                .filter(o -> policy.eligible().isSatisfiedBy(o) != new ReturnPolicy(TODAY, false).eligible().isSatisfiedBy(o))
                .map(Order::id).toList();
        say("pedidos que mudaram de resposta: %s", changed);
        say("a janela do arrependimento agora: %s", OrderSpecs.deliveredWithin(7, TODAY)
                .or(OrderSpecs.vip().and(OrderSpecs.deliveredWithin(30, TODAY))).describe());
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: a especificação como dado, avaliada e traduzida");
        section("A mesma árvore vira o WHERE");
        say("elegível:  WHERE %s", Specs.toSql(ReturnRules.ELIGIBLE, TODAY));
        say("lembrete:  WHERE %s", Specs.toSql(ReturnRules.LAST_DAY_REMINDER, TODAY));
        say("colunas lidas: %s (o índice certo para o job)", Specs.columns(ReturnRules.LAST_DAY_REMINDER));

        section("... e o predicado em memória, com a mesma resposta do after");
        ReturnPolicy after = new ReturnPolicy(TODAY, true);
        boolean same = Sample.ORDERS.stream()
                .allMatch(o -> Specs.test(ReturnRules.ELIGIBLE, o, TODAY) == after.eligible().isSatisfiedBy(o));
        say("elegíveis: %s · iguais ao ReturnPolicy com VIP: %s",
                Sample.ORDERS.stream().filter(Specs.predicate(ReturnRules.ELIGIBLE, TODAY)).map(Order::id).toList(),
                same ? "sim, nos 7 pedidos" : "NÃO");
        say("O-2 → %s", String.join(" · ", Specs.unmet(ReturnRules.ELIGIBLE, Sample.ORDERS.get(1), TODAY)));

        section("Por que como dado");
        say("No after, cada folha é uma lambda: dá para avaliar, mas não para traduzir. Por isso");
        say("repo.matching() lia a tabela inteira. Records selados dizem o que a regra é, e cada");
        say("operação (test, toSql, describe, unmet, columns) é um switch exaustivo: o Interpreter do 23.");
        say("O \"hoje\" sai da construção da regra: ReturnRules são constantes, e a data entra na hora de usar.");
    }

    private static void header() {
        say("%-4s %-24s %-14s %-10s %s", "", "pedido", "tela (botão)", "API", "lembrete");
    }

    private static void row(Order o, String page, String api, String reminder) {
        say("%-4s %-24s %-14s %-10s %s", o.id(), o.product(), page, api, reminder);
    }

    private static String mark(boolean v, boolean bad) {
        return (v ? "sim" : "não") + (bad ? " 💥" : "");
    }
}
