package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.Sample;
import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Money;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.Domain.OrderStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * O tradutor do ACL: o único lugar que sabe o que é "08", "1.299,00", "SP01-" e "ddMMyy".
 * Traduz nos dois sentidos e falha alto quando o ERP manda algo que ele não conhece.
 */
public final class ErpTranslator {

    /** Erro de tradução: o ERP mandou algo fora do contrato combinado. */
    public static final class ErpTranslationException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public ErpTranslationException(String message) {
            super(message);
        }
    }

    private static final Map<String, OrderStatus> STATUS = Map.of(
            "01", OrderStatus.OPEN, "03", OrderStatus.INVOICED, "05", OrderStatus.SHIPPED,
            "06", OrderStatus.DELIVERED, "07", OrderStatus.CANCELLED_BY_CUSTOMER, "08", OrderStatus.CANCELLED_BY_STORE);

    /** O formato que o ERP grava: "1.299,00" ou "1299,00", sempre com duas casas. O resto é recusado. */
    private static final Pattern VALOR = Pattern.compile("(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}");

    /** A filial em que o sistema novo cria pedidos: decisão do ACL, o domínio não sabe que filial existe. */
    static final String DEFAULT_BRANCH = "SP01";

    public Order toDomain(Map<String, String> r) {
        String id = r.get("NUMPED");
        OrderStatus status = STATUS.get(r.get("STATUS"));
        if (status == null) {
            throw new ErpTranslationException("código de status \"" + r.get("STATUS") + "\" desconhecido no pedido " + id);
        }
        String[] c = r.get("CLIENTE").split(";");
        List<Line> lines = new ArrayList<>();
        for (String item : r.get("ITENS").split("\\|")) {
            String[] f = item.split(":");
            lines.add(new Line(sku(f[0]), Integer.parseInt(f[1]), money(f[2], id)));
        }
        Order o = new Order(id, new Customer(c[0], c[1], c[2]), lines, status, date(r.get("DTEMIS")));
        if (o.total().cents() != money(r.get("VLRTOT"), id).cents()) {
            throw new ErpTranslationException("VLRTOT " + r.get("VLRTOT") + " não bate com os itens do pedido " + id);
        }
        return o;
    }

    /** Confere o formato antes de converter: "12,5" e "1.299" não viram R$ 1,25 e R$ 12,99. */
    public static Money money(String erp) {
        if (erp == null || !VALOR.matcher(erp).matches()) {
            throw new ErpTranslationException("valor \"" + erp + "\" fora do formato 1.299,00");
        }
        return new Money(LegacyErp.cents(erp));
    }

    private static Money money(String erp, String id) {
        try {
            return money(erp);
        } catch (ErpTranslationException e) {
            throw new ErpTranslationException(e.getMessage() + " no pedido " + id);
        }
    }

    public static LocalDate date(String ddMMyy) {
        return LocalDate.parse(ddMMyy, Sample.DDMMYY);
    }

    /** "SP01-SKU123" → "SKU123": a filial fica do lado de cá da fronteira. */
    public static String sku(String erp) {
        return erp.substring(erp.indexOf('-') + 1);
    }

    public String toErpCustomer(Customer c) {
        return c.name() + ";" + c.street() + ";" + c.cep();
    }

    public String toErpItems(List<Line> lines) {
        return lines.stream()
                .map(l -> DEFAULT_BRANCH + "-" + l.sku() + ":" + l.qty() + ":" + LegacyErp.valor(l.unit().cents()))
                .collect(Collectors.joining("|"));
    }

    public String toErpDate(LocalDate d) {
        return d.format(Sample.DDMMYY);
    }

    public String toErpOrigin(CancelReason reason) {
        return reason == CancelReason.STORE ? "L" : "C";
    }

    /** As respostas de erro do ERP também são traduzidas: o domínio nunca vê "ERRO 14". */
    public String cancelMessage(String erpAnswer) {
        if (erpAnswer.equals("OK")) {
            return "cancelado";
        }
        return switch (erpAnswer.substring(0, 7)) {
            case "ERRO 02" -> "pedido não encontrado";
            case "ERRO 11" -> "já estava cancelado";
            case "ERRO 14" -> "já saiu para entrega";
            default -> throw new ErpTranslationException("resposta desconhecida do ERP: " + erpAnswer);
        };
    }
}
