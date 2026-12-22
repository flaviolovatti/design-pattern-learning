package designpatterns.idioms.adt;

import static designpatterns.common.Console.brl;
import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.idioms.adt.after.PagamentoVisitor;
import designpatterns.idioms.adt.before.Taxas;
import designpatterns.idioms.adt.modern.Pagamentos;

import java.util.Arrays;
import java.util.Locale;

/**
 * Demo de tipos algébricos (sealed + records + switch) com taxas por meio de pagamento em 4 cenários.
 * Acompanhe a saída junto com docs/idioms/55-algebraic-data-types.html.
 */
public class AdtDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_visitor();
        scenario3_modern();
        scenario4_closedSet();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: o meio novo cai no \"return 0\"");
        var pix = new Taxas.Pagamento("PIX", 10_000, 1);
        var cartao = new Taxas.Pagamento("CARTAO", 10_000, 3);
        var carteira = new Taxas.Pagamento("CARTEIRA", 10_000, 1);   // meio lançado semana passada
        say("Pix      R$ 100,00  taxa %s", brl(Taxas.taxa(pix)));
        say("Cartão 3x R$ 100,00 taxa %s", brl(Taxas.taxa(cartao)));
        say("Carteira R$ 100,00  taxa %s   ← deveria ser R$ 1,20", brl(Taxas.taxa(carteira)));
        try {
            Taxas.descricao(carteira);
        } catch (IllegalStateException e) {
            say("descricao(carteira) → %s (só em produção)", e.getMessage());
        }
        say("o compilador não avisa nada: a taxa errada é silenciosa e a descrição só quebra na execução.");
    }

    static void scenario2_visitor() {
        title("Cenário 2 — Depois: Visitor, o esquecimento vira erro de compilação");
        var p = new PagamentoVisitor.Cartao(10_000, 3);
        say("taxa do cartão 3x: %s", brl(p.aceitar(PagamentoVisitor.TAXA)));
        say("para acrescentar a Carteira: uma classe, um método no Visitante e um em cada visitante existente.");
        say("custo: cada classe precisa de um aceitar() e cada operação nova vira um visitante inteiro.");
    }

    static void scenario3_modern() {
        title("Cenário 3 — Java moderno: sealed + records + switch exaustivo");
        Pagamentos.Pagamento[] lote = {
                new Pagamentos.Pix(10_000), new Pagamentos.Cartao(10_000, 1), new Pagamentos.Cartao(10_000, 3),
                new Pagamentos.Boleto(10_000), new Pagamentos.Carteira(10_000, "MeuPay")};
        for (var p : lote) {
            say("%-16s taxa %s", Pagamentos.descricao(p), brl(Pagamentos.taxa(p)));
        }
        section("Estado inválido não nasce");
        try {
            new Pagamentos.Cartao(10_000, 0);
        } catch (IllegalArgumentException e) {
            say("new Cartao(10000, 0) → %s", e.getMessage());
        }
    }

    static void scenario4_closedSet() {
        title("Cenário 4 — O conjunto fechado é visível em tempo de execução");
        var variantes = Arrays.stream(Pagamentos.Pagamento.class.getPermittedSubclasses()).map(Class::getSimpleName).toList();
        say("variantes permitidas: %s", variantes);
        say("o switch de taxa() e o de descricao() cobrem as %d. Uma quinta em \"permits\" faz os dois deixarem de compilar.", variantes.size());
    }
}
