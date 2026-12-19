package designpatterns.structural.adapter.before;

import designpatterns.structural.adapter.ThirdParty;

import java.util.Map;

/**
 * ANTES: o serviço de checkout fala direto com os dois SDKs.
 *
 * <ul>
 *   <li>Conversões de unidade espalhadas: {@code cents / 100.0} vira double, e o SDK trunca.
 *       R$ 19,99 vira 1998 centavos cobrados (0,1 + 0,2 ≠ 0,3, em versão financeira).</li>
 *   <li>Códigos de terceiros ("51", "REJ") vazam para o domínio e se repetem em cada serviço que cobra.</li>
 *   <li>Trocar de gateway, ou adicionar um, é editar todos os serviços que cobram.</li>
 * </ul>
 */
public class CheckoutService {

    private final String provider;
    private final ThirdParty.PagFacilSdk pagFacil;
    private final ThirdParty.LegacyBankClient legacy;

    public CheckoutService(String provider, ThirdParty.PagFacilSdk pagFacil, ThirdParty.LegacyBankClient legacy) {
        this.provider = provider;
        this.pagFacil = pagFacil;
        this.legacy = legacy;
    }

    public String pay(String orderId, long cents, String card) {
        if (provider.equals("pagfacil")) {
            try {
                String resp = pagFacil.autorizar(card, cents / 100.0, orderId);
                String code = resp.split("\\|")[0];
                if (code.equals("00")) return "PAGO";
                if (code.equals("51")) return "RECUSADO: 51";       // o que é 51? o front que descubra
                return "ERRO: " + code;
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);                       // checked exception embrulhada às pressas
            }
        } else {
            Map<String, String> r = legacy.executeSale(Map.of("AMOUNT_CENTS", String.valueOf(cents), "CARD", card, "REF", orderId));
            return r.get("STATUS").equals("OK") ? "PAGO" : "RECUSADO: " + r.get("MSG");
        }
    }
}
