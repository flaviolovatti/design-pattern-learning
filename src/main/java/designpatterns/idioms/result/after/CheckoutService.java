package designpatterns.idioms.result.after;

import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.CheckoutRequest.Line;
import designpatterns.idioms.result.Inventory;
import designpatterns.idioms.result.Sample;

import java.util.List;

/**
 * Depois: validar → reservar → cobrar, encadeados com flatMap. Cada passo devolve Result;
 * erro de negócio é valor, e a reserva é liberada quando a cobrança falha.
 */
public final class CheckoutService {

    private final Inventory inventory;
    private final CardPayments payments;
    private int nextOrder = 5001;

    public CheckoutService(Inventory inventory, CardPayments payments) {
        this.inventory = inventory;
        this.payments = payments;
    }

    public Result<Order, CheckoutError> checkout(CheckoutRequest r) {
        return validate(r)
                .flatMap(this::reserve)
                .flatMap(lines -> pay(r.card(), lines));
    }

    /** Todos os problemas de uma vez. */
    static Result<CheckoutRequest, CheckoutError> validate(CheckoutRequest r) {
        Validation v = new Validation()
                .check(r.cep().matches("\\d{5}-\\d{3}"), "CEP inválido: " + r.cep())
                .check(!r.number().isBlank(), "o número do endereço é obrigatório");
        for (Line l : r.lines()) {
            v.check(l.qty() >= 1, "a quantidade de " + l.sku() + " deve ser pelo menos 1");
        }
        Result<CheckoutRequest, List<String>> checked = v.toResult(() -> r);
        return checked.fold(ps -> Result.failure(CheckoutError.invalid(ps)), Result::success);
    }

    private Result<List<Line>, CheckoutError> reserve(CheckoutRequest r) {
        for (Line l : r.lines()) {
            int have = inventory.available(l.sku());
            if (have < l.qty()) {
                return Result.failure(CheckoutError.outOfStock(l.sku(), l.qty(), have));
            }
        }
        r.lines().forEach(l -> inventory.reserve(l.sku(), l.qty()));
        return Result.success(r.lines());
    }

    private Result<Order, CheckoutError> pay(String card, List<Line> lines) {
        long total = Sample.total(lines);
        try {
            return payments.charge(card, total)
                    .onFailure(e -> release(lines))
                    .map(tx -> {
                        lines.forEach(l -> inventory.confirm(l.sku(), l.qty()));
                        return new Order("P-" + nextOrder++, total, tx);
                    });
        } catch (RuntimeException infra) {
            release(lines);   // Result não substitui o finally: falha de infra também precisa devolver a reserva
            throw infra;
        }
    }

    private void release(List<Line> lines) {
        lines.forEach(l -> inventory.release(l.sku(), l.qty()));
    }
}
