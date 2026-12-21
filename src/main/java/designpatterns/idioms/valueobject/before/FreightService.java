package designpatterns.idioms.valueobject.before;

import designpatterns.idioms.valueobject.FreightApi;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Antes: o CEP é uma String. O cache de cotações e a lista de bloqueio comparam texto,
 * então "01310100" e "01310-100" são CEPs diferentes.
 */
public final class FreightService {

    private final FreightApi api;
    private final Set<String> blocked;
    private final Map<String, Long> cache = new HashMap<>();

    public FreightService(FreightApi api, Set<String> blocked) {
        this.api = api;
        this.blocked = blocked;
    }

    public boolean isBlocked(String cep) {
        return blocked.contains(cep);
    }

    public long quoteCents(String cep) {
        return cache.computeIfAbsent(cep, api::quoteCents);
    }
}
