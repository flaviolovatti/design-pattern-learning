package designpatterns.architecture.servicelayer;

import designpatterns.architecture.servicelayer.Shop.OrderRow;

/**
 * Cinco pedidos:
 * P-2001 da ana, PAGO, R$ 459,80, 2 unidades reservadas;
 * P-2002 do bruno, aguardando pagamento há 30 h, 3 unidades reservadas;
 * P-2003 da carla, ENVIADO, R$ 899,00;
 * P-2004 do davi, PAGO, R$ 129,90, 1 unidade reservada;
 * P-2005 da ana, aguardando pagamento há 2 h, 1 unidade reservada.
 */
public final class Sample {

    private Sample() {
    }

    public static Shop shop() {
        Shop s = new Shop();
        s.add(new OrderRow("P-2001", "ana", "SKU-TECLADO", 45_980, 3, Status.PAGO, 2), true);
        s.add(new OrderRow("P-2002", "bruno", "SKU-CABO", 18_970, 30, Status.AGUARDANDO_PAGAMENTO, 3), false);
        s.add(new OrderRow("P-2003", "carla", "SKU-MONITOR", 89_900, 50, Status.ENVIADO, 0), true);
        s.add(new OrderRow("P-2004", "davi", "SKU-MOUSE", 12_990, 5, Status.PAGO, 1), true);
        s.add(new OrderRow("P-2005", "ana", "SKU-HUB", 7_990, 2, Status.AGUARDANDO_PAGAMENTO, 1), false);
        s.takeTrace();
        return s;
    }
}
