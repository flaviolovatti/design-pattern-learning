package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.Sample;
import designpatterns.architecture.acl.Sample.Feature;
import designpatterns.architecture.acl.Sample.NewOrderInput;
import designpatterns.architecture.acl.Sample.Request;
import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Money;
import designpatterns.architecture.acl.after.Domain.Order;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O Strangler Fig: fica na frente dos dois sistemas e decide, por funcionalidade, quem atende.
 * LEGACY manda tudo para o ERP (pelo ACL); SHADOW responde com o legado e compara com o novo
 * (só leituras); NEW manda para o novo uma porcentagem dos clientes (canário) e o resto para o legado.
 * Depois de cada escrita no legado, sincroniza o pedido na base nova.
 */
public final class StranglerRouter {

    public enum Mode { LEGACY, SHADOW, NEW }

    public record Rule(Mode mode, int percentToNew) { }

    /** Contadores por funcionalidade. */
    public static final class Stats {
        public int requests, toLegacy, toNew, errors, divergences, missingInNew;
    }

    private final LegacyErp erp;
    private final OrderBackend legacy;
    private final NewBackend fresh;
    private final ErpTranslator t = new ErpTranslator();
    private final Map<Feature, Rule> rules = new EnumMap<>(Feature.class);
    private final Map<Feature, Stats> stats = new EnumMap<>(Feature.class);
    private final List<String> samples = new ArrayList<>();

    public StranglerRouter(LegacyErp erp, NewBackend fresh) {
        this.erp = erp;
        this.legacy = new LegacyBackend(erp);
        this.fresh = fresh;
        for (Feature f : Feature.values()) {
            rules.put(f, new Rule(Mode.LEGACY, 0));
            stats.put(f, new Stats());
        }
    }

    public StranglerRouter route(Feature f, Mode mode, int percentToNew) {
        rules.put(f, new Rule(mode, percentToNew));
        return this;
    }

    public Stats stats(Feature f) {
        return stats.get(f);
    }

    /** Até 3 exemplos de divergência ou erro, para a demo mostrar. */
    public List<String> samples() {
        return samples;
    }

    /**
     * O balde do cliente (0 a 99): o mesmo cliente cai sempre do mesmo lado. O hashCode é
     * misturado antes do módulo porque "cliente-1", "cliente-2"... têm hashes vizinhos.
     */
    public static int bucket(String customer) {
        return Math.floorMod(customer.hashCode() * 0x9E3779B1, 100);
    }

    public void handle(Request r) {
        Rule rule = rules.get(r.feature());
        Stats s = stats.get(r.feature());
        s.requests++;
        boolean toNew = rule.mode() == Mode.NEW && bucket(r.customer()) < rule.percentToNew();
        OrderBackend target = toNew ? fresh : legacy;
        if (toNew) {
            s.toNew++;
        } else {
            s.toLegacy++;
        }
        switch (r.feature()) {
            case CONSULTA -> {
                Optional<Order> answer = target.find(r.orderId());
                if (answer.isEmpty()) {
                    s.errors++;
                    note(r, target.name() + ": pedido não encontrado");
                }
                if (rule.mode() == Mode.SHADOW) {
                    shadow(r, answer, s);
                }
            }
            case CRIACAO -> {
                NewOrderInput in = Sample.newOrder(r);
                List<Line> lines = new ArrayList<>();
                for (Object[] l : in.lines()) {
                    lines.add(new Line((String) l[0], (Integer) l[1], new Money((Long) l[2])));
                }
                target.create(new Customer(in.name(), in.street(), in.cep()), lines, Sample.TODAY);
            }
            case CANCELAMENTO -> {
                CancelResult res = target.cancel(r.orderId(), r.byStore() ? CancelReason.STORE : CancelReason.CUSTOMER);
                if (!res.ok() && (res.message().startsWith("pedido não") || res.message().endsWith("não implementado"))) {
                    s.errors++;
                    note(r, target.name() + ": " + res.message());
                }
                if (!toNew && res.ok()) {
                    sync(r.orderId());
                }
            }
        }
    }

    /** O modo sombra: o cliente recebe a resposta do legado; o novo é consultado e comparado, sem efeito. */
    private void shadow(Request r, Optional<Order> fromLegacy, Stats s) {
        Optional<Order> fromNew = fresh.find(r.orderId());
        if (fromNew.isEmpty()) {
            s.missingInNew++;
            note(r, "sombra: " + r.orderId() + " não existe no novo");
            return;
        }
        Order a = fromLegacy.orElseThrow();
        Order b = fromNew.get();
        if (!a.total().equals(b.total()) || a.status() != b.status() || !a.issuedOn().equals(b.issuedOn())) {
            s.divergences++;
            note(r, "sombra: " + r.orderId() + " legado " + a.total() + " × novo " + b.total());
        }
    }

    /** Escrita feita no legado é copiada para a base nova (no mundo real: CDC ou eventos). */
    private void sync(String id) {
        Map<String, String> r = erp.consulta(id);
        if (r != null && fresh.find(id).isPresent()) {
            fresh.load(t.toDomain(r));
        }
    }

    private void note(Request r, String text) {
        if (samples.size() < 3) {
            samples.add("#" + r.n() + " " + text);
        }
    }
}
