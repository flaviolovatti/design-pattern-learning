package designpatterns.principles.ocp.modern;

import designpatterns.principles.ocp.modern.Promotions.BuyThreePayTwo;
import designpatterns.principles.ocp.modern.Promotions.Campaign;
import designpatterns.principles.ocp.modern.Promotions.CategoryPercent;
import designpatterns.principles.ocp.modern.Promotions.FixedOffAbove;
import designpatterns.principles.ocp.modern.Promotions.FreeShippingAbove;
import designpatterns.principles.ocp.modern.Promotions.Progressive;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Campanhas como dados: cada linha da configuração vira um record. Campanha nova de um tipo
 * que já existe é só uma linha a mais, sem compilar nada. Tipo novo continua sendo código.
 */
public final class RuleConfig {

    private RuleConfig() {
    }

    private static final Map<String, Function<Map<String, String>, Campaign>> KINDS = new LinkedHashMap<>();

    static {
        KINDS.put("percent", a -> new CategoryPercent(a.get("categoria"), Integer.parseInt(a.get("pct"))));
        KINDS.put("leve3pague2", a -> new BuyThreePayTwo(a.get("categoria")));
        KINDS.put("progressivo", a -> {
            String[] t = a.get("faixas").split(",");
            String[] f1 = t[0].split(":");
            String[] f2 = t[1].split(":");
            return new Progressive(Long.parseLong(f1[0]) * 100, Integer.parseInt(f1[1]), Long.parseLong(f2[0]) * 100, Integer.parseInt(f2[1]));
        });
        KINDS.put("fixo", a -> new FixedOffAbove(Long.parseLong(a.get("minimo")) * 100, Long.parseLong(a.get("valor")) * 100));
        KINDS.put("frete", a -> new FreeShippingAbove(Long.parseLong(a.get("minimo")) * 100));
    }

    /** Lê linhas como {@code percent categoria=CASA pct=15}; recusa na carga um tipo que não existe. */
    public static List<Campaign> parse(List<String> lines) {
        List<Campaign> out = new ArrayList<>();
        for (String line : lines) {
            String[] parts = line.trim().split("\\s+");
            Function<Map<String, String>, Campaign> kind = KINDS.get(parts[0]);
            if (kind == null) {
                throw new IllegalArgumentException("tipo de campanha desconhecido na configuração: " + parts[0]
                        + " (conhecidos: " + String.join(", ", KINDS.keySet()) + ")");
            }
            Map<String, String> args = new LinkedHashMap<>();
            for (int i = 1; i < parts.length; i++) {
                String[] kv = parts[i].split("=", 2);
                args.put(kv[0], kv[1]);
            }
            out.add(kind.apply(args));
        }
        return out;
    }
}
