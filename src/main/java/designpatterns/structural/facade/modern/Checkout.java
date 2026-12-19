package designpatterns.structural.facade.modern;

import designpatterns.structural.facade.Subsystems.World;

import java.util.ArrayList;
import java.util.List;

/**
 * MODERNO: a mesma fachada, com duas mudanças.
 * <ul>
 *   <li>O resultado é um tipo selado, e não uma String: quem chama é obrigado pelo compilador a tratar
 *       aprovado, recusado e falha compensada.</li>
 *   <li>Os passos e suas compensações são uma lista de {@link Step}. A fachada executa em ordem e,
 *       se um falha, desfaz os anteriores na ordem inversa. Passo novo é uma linha, não um try aninhado.</li>
 * </ul>
 * Num projeto com módulos (JPMS), só o pacote da fachada seria exportado no {@code module-info.java};
 * os subsistemas ficariam internos ao módulo, e "não usar direto" deixaria de ser convenção.
 */
public final class Checkout {

    public sealed interface Outcome {
        record Placed(String tracking, String invoice) implements Outcome { }
        record Declined(String reason) implements Outcome { }
        record RolledBack(String failedStep, List<String> undone) implements Outcome { }
    }

    /** Um passo com a sua compensação. */
    record Step(String name, Runnable action, Runnable undo) { }

    private final World w;

    public Checkout(World w) {
        this.w = w;
    }

    public Outcome place(String sku, int qty, long cents, String card, String address) {
        String[] pay = new String[1], tracking = new String[1], invoice = new String[1];
        List<Step> steps = List.of(
                new Step("estoque", () -> w.inventory().reserve(sku, qty), () -> w.inventory().release(sku, qty)),
                new Step("pagamento", () -> pay[0] = w.payments().charge(card, cents), () -> w.payments().refund(pay[0])),
                new Step("frete", () -> tracking[0] = w.shipping().createLabel(address), () -> { }),
                new Step("nota fiscal", () -> invoice[0] = w.invoicing().issue(pay[0], cents), () -> { }));
        List<Step> done = new ArrayList<>();
        for (Step s : steps) {
            try {
                s.action().run();
                done.add(s);
            } catch (IllegalStateException e) {
                List<String> undone = new ArrayList<>();
                for (int i = done.size() - 1; i >= 0; i--) {
                    done.get(i).undo().run();
                    undone.add(done.get(i).name());
                }
                // falhar antes de cobrar é recusa normal; falhar depois de cobrar é incidente compensado
                return pay[0] == null ? new Outcome.Declined(e.getMessage()) : new Outcome.RolledBack(s.name() + ": " + e.getMessage(), undone);
            }
        }
        return new Outcome.Placed(tracking[0], invoice[0]);
    }
}
