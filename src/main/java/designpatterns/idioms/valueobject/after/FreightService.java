package designpatterns.idioms.valueobject.after;

import designpatterns.idioms.valueobject.FreightApi;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Depois: o cache e a lista de bloqueio usam Cep como chave. Como Cep compara pelos dígitos,
 * as três formas do mesmo CEP caem na mesma entrada.
 */
public final class FreightService {

    private final FreightApi api;
    private final Set<Cep> blocked;
    private final Map<Cep, Money> cache = new HashMap<>();

    public FreightService(FreightApi api, Set<String> blockedRaw) {
        this.api = api;
        this.blocked = blockedRaw.stream().map(Cep::parse).collect(Collectors.toUnmodifiableSet());
    }

    public boolean isBlocked(Cep cep) {
        return blocked.contains(cep);
    }

    public Money quote(Cep cep) {
        return cache.computeIfAbsent(cep, c -> Money.brl(api.quoteCents(c.digits())));
    }
}
