package designpatterns.architecture.acl.before;

import designpatterns.architecture.acl.LegacyErp;

import java.util.Locale;

/** Tela "meu pedido" do app novo: lê o registro do ERP e decide o texto de cada código. */
public final class OrderScreen {

    private final LegacyErp erp;

    public OrderScreen(LegacyErp erp) {
        this.erp = erp;
    }

    public String line(String numped) {
        LegacyOrder o = LegacyOrder.from(erp.consulta(numped));
        String status;
        if (o.statusErp.equals("03")) {
            status = "faturado";
        } else if (o.statusErp.equals("05")) {
            status = "em transporte";
        } else if (o.statusErp.equals("06")) {
            status = "entregue";
        } else if (o.statusErp.equals("07")) {
            status = "cancelado";
        } else {
            status = "em aberto";          // "08" e qualquer código novo caem aqui
        }
        // 💥 "1.299,00" vira "1.299.00": NumberFormatException nos pedidos de mil reais ou mais
        double total = Double.parseDouble(o.vlrtot.replace(",", "."));
        return o.codigoErp + " · " + status + " · " + String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", total);
    }
}
