package designpatterns.architecture.acl.before;

import java.util.Map;

/**
 * O "pedido" do sistema novo, contaminado pelo ERP: os campos são os do registro legado,
 * com os mesmos nomes e os mesmos formatos de texto. Quem usa precisa saber o que é "08".
 */
public final class LegacyOrder {

    public String codigoErp;
    public String filial;
    public String statusErp;
    public String vlrtot;
    public String cliente;
    public String itens;
    public String dtemis;

    public static LegacyOrder from(Map<String, String> r) {
        LegacyOrder o = new LegacyOrder();
        o.codigoErp = r.get("NUMPED");
        o.statusErp = r.get("STATUS");
        o.vlrtot = r.get("VLRTOT");
        o.cliente = r.get("CLIENTE");
        o.itens = r.get("ITENS");
        o.filial = o.itens.substring(0, 4);   // a filial do primeiro item, "porque sempre foi assim"
        o.dtemis = r.get("DTEMIS");
        return o;
    }
}
