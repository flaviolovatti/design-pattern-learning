package designpatterns.idioms.result.modern;

import static designpatterns.common.Console.brl;

import designpatterns.idioms.result.CardDeclinedException;
import designpatterns.idioms.result.CardGateway;
import designpatterns.idioms.result.CheckoutRequest;
import designpatterns.idioms.result.CheckoutRequest.Line;
import designpatterns.idioms.result.InfraException;
import designpatterns.idioms.result.Inventory;
import designpatterns.idioms.result.Response;
import designpatterns.idioms.result.Sample;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Moderno: Result selado com dois records, erros de domínio selados, e o controller traduzindo
 * cada caso com um switch de record patterns, sem default. Um erro novo não compila até ser tratado.
 */
public final class Checkout {

    private Checkout() {
    }

    // ---------- o Result ----------

    public sealed interface Result<T> permits Ok, Err {

        default <U> Result<U> map(Function<? super T, ? extends U> f) {
            return switch (this) {
                case Ok<T>(var value) -> new Ok<>(f.apply(value));
                case Err<T>(var error) -> new Err<>(error);
            };
        }

        default <U> Result<U> flatMap(Function<? super T, Result<U>> f) {
            return switch (this) {
                case Ok<T>(var value) -> f.apply(value);
                case Err<T>(var error) -> new Err<>(error);
            };
        }

        /**
         * Ponte com APIs que lançam: a exceção esperada vira Err; qualquer outra continua subindo.
         */
        static <T, X extends Exception> Result<T> attempt(Call<T> call, Class<X> expected, Function<X, CheckoutError> toError) {
            try {
                return new Ok<>(call.run());
            } catch (Exception e) {
                if (expected.isInstance(e)) {
                    return new Err<>(toError.apply(expected.cast(e)));
                }
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new IllegalStateException(e);
            }
        }
    }

    public record Ok<T>(T value) implements Result<T> { }

    public record Err<T>(CheckoutError error) implements Result<T> { }

    @FunctionalInterface
    public interface Call<T> {
        T run() throws Exception;
    }

    // ---------- os erros de negócio ----------

    public sealed interface CheckoutError permits InvalidInput, OutOfStock, Declined { }

    public record InvalidInput(List<String> problems) implements CheckoutError {
        public InvalidInput {
            problems = List.copyOf(problems);
        }
    }

    public record OutOfStock(String sku, int wanted, int available) implements CheckoutError { }

    public record Declined(String reason) implements CheckoutError { }

    public record Order(String id, long totalCents, String transaction) { }

    // ---------- o serviço ----------

    public static final class Service {
        private final Inventory inventory;
        private final CardGateway gateway;
        private int nextOrder = 5001;
        private int converted;

        public Service(Inventory inventory, CardGateway gateway) {
            this.inventory = inventory;
            this.gateway = gateway;
        }

        public Result<Order> checkout(CheckoutRequest r) {
            return validate(r)
                    .flatMap(this::reserve)
                    .flatMap(lines -> pay(r.card(), lines));
        }

        static Result<CheckoutRequest> validate(CheckoutRequest r) {
            List<String> problems = new ArrayList<>();
            if (!r.cep().matches("\\d{5}-\\d{3}")) problems.add("CEP inválido: " + r.cep());
            if (r.number().isBlank()) problems.add("o número do endereço é obrigatório");
            r.lines().stream().filter(l -> l.qty() < 1)
                    .forEach(l -> problems.add("a quantidade de " + l.sku() + " deve ser pelo menos 1"));
            return problems.isEmpty() ? new Ok<>(r) : new Err<>(new InvalidInput(problems));
        }

        private Result<List<Line>> reserve(CheckoutRequest r) {
            for (Line l : r.lines()) {
                int have = inventory.available(l.sku());
                if (have < l.qty()) {
                    return new Err<>(new OutOfStock(l.sku(), l.qty(), have));
                }
            }
            r.lines().forEach(l -> inventory.reserve(l.sku(), l.qty()));
            return new Ok<>(r.lines());
        }

        private Result<Order> pay(String card, List<Line> lines) {
            long total = Sample.total(lines);
            Result<String> charged;
            try {
                charged = Result.attempt(() -> gateway.charge(card, total), CardDeclinedException.class, e -> {
                    converted++;
                    return new Declined(e.reason());
                });
            } catch (RuntimeException infra) {
                release(lines);
                throw infra;
            }
            if (charged instanceof Err<String>) {
                release(lines);
            }
            return charged.map(tx -> {
                lines.forEach(l -> inventory.confirm(l.sku(), l.qty()));
                return new Order("P-" + nextOrder++, total, tx);
            });
        }

        private void release(List<Line> lines) {
            lines.forEach(l -> inventory.release(l.sku(), l.qty()));
        }

        /** Quantas exceções do SDK o attempt converteu em Err. */
        public int converted() {
            return converted;
        }
    }

    // ---------- o controller ----------

    /** Cada caso tem a sua resposta; sem default, um CheckoutError novo é erro de compilação aqui. */
    public static Response toHttp(Result<Order> result) {
        return switch (result) {
            case Ok<Order>(Order o) -> new Response(201, "pedido " + o.id() + " confirmado: " + brl(o.totalCents()));
            case Err<Order>(InvalidInput(var problems)) -> new Response(422, "Corrija: " + String.join("; ", problems));
            case Err<Order>(OutOfStock(var sku, var wanted, var available)) ->
                    new Response(409, sku + " esgotado: você pediu " + wanted + ", temos " + available);
            case Err<Order>(Declined(var reason)) -> new Response(402, "Cartão recusado (" + reason + "). Use outro cartão.");
        };
    }

    /** Qual caso do switch respondeu (para a demo mostrar). */
    public static String caseOf(Result<Order> result) {
        return switch (result) {
            case Ok<Order> ok -> "Ok(Order)";
            case Err<Order>(InvalidInput i) -> "Err(InvalidInput(" + i.problems().size() + " problemas))";
            case Err<Order>(OutOfStock o) -> "Err(OutOfStock(" + o.sku() + "))";
            case Err<Order>(Declined d) -> "Err(Declined(\"" + d.reason() + "\"))";
        };
    }

    public static Response submit(Service service, CheckoutRequest r) {
        try {
            return toHttp(service.checkout(r));
        } catch (InfraException e) {
            return new Response(503, "Estamos com instabilidade. Nada foi cobrado; tente em alguns minutos.");
        }
    }
}
