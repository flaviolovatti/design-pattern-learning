package designpatterns.architecture.repository.after;

import designpatterns.architecture.repository.after.Order.Item;
import designpatterns.architecture.repository.after.Order.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * O teste de contrato: as mesmas verificações contra qualquer implementação de OrderRepository.
 * Se a de memória passa e a de banco passa, os testes dos serviços podem usar a de memória.
 */
public final class RepositoryContract {

    private RepositoryContract() {
    }

    public record Check(String name, boolean ok) { }

    public static List<Check> run(Supplier<OrderRepository> fresh) {
        List<Check> out = new ArrayList<>();
        OrderRepository repo = fresh.get();
        Order o = new Order("T-1", "teste", Status.PAGO, List.of(new Item("SKU-1", 2, 1_000)), "Rua A, 1");
        repo.save(o);
        out.add(new Check("save e findById devolvem o mesmo pedido",
                repo.findById("T-1").map(f -> f.totalCents() == 2_000 && f.address().equals("Rua A, 1")).orElse(false)));
        out.add(new Check("findById de id inexistente é vazio", repo.findById("T-9").isEmpty()));

        Order loaded = repo.findById("T-1").orElseThrow();
        loaded.changeAddress("Rua B, 2");
        out.add(new Check("mudar sem save não altera o guardado",
                repo.findById("T-1").orElseThrow().address().equals("Rua A, 1")));
        repo.save(loaded);
        out.add(new Check("save grava a mudança", repo.findById("T-1").orElseThrow().address().equals("Rua B, 2")));

        repo.save(new Order("T-2", "teste", Status.PAGO, List.of(new Item("SKU-2", 1, 500)), "Rua C, 3"));
        out.add(new Check("ordersOf traz os pedidos do cliente com os itens",
                repo.ordersOf("teste").stream().mapToInt(x -> x.items().size()).sum() == 2));

        Order c = repo.findById("T-2").orElseThrow();
        c.cancel();
        repo.save(c);
        out.add(new Check("revenueCents ignora cancelados", repo.revenueCents() == 2_000));
        return out;
    }
}
