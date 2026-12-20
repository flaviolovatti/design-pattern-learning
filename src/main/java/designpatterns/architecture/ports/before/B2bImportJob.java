package designpatterns.architecture.ports.before;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.Database;
import designpatterns.architecture.ports.MailServer;
import designpatterns.architecture.ports.PagaFacilSdk;
import designpatterns.architecture.ports.PixNowApi;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * A importação noturna dos pedidos B2B por CSV. Nasceu como cópia do controller; desde então o
 * controller mudou (frete grátis, cobrar antes de reservar) e o job não acompanhou.
 */
public final class B2bImportJob {

    private final Database db;
    private final PagaFacilSdk pagaFacil;
    private final PixNowApi pixNow;
    private final MailServer mail;

    public B2bImportJob(Database db, PagaFacilSdk pagaFacil, PixNowApi pixNow, MailServer mail) {
        this.db = db;
        this.pagaFacil = pagaFacil;
        this.pixNow = pixNow;
        this.mail = mail;
    }

    public List<String> run(List<String> csv) {
        List<String> report = new ArrayList<>();
        for (String line : csv) {
            String[] f = line.split(";");
            String customer = f[0];
            String[] item = f[2].split(":");
            String sku = item[0];
            int qty = Integer.parseInt(item[1]);
            if (db.selectStock(sku) < qty) {
                report.add(customer + " · sem estoque");
                continue;
            }
            db.updateStock(sku, -qty);                            // reserva antes de cobrar
            BigDecimal total = BigDecimal.valueOf(db.selectPrice(sku) * qty + 1990, 2);  // frete sempre

            boolean approved;
            if (Config.gateway.equals("pixnow")) {
                approved = pixNow.cobrar(f[3], total.longValue()).status() == 201;   // o PixNow quer centavos
            } else {
                approved = "APPROVED".equals(pagaFacil.charge(f[3], total).get("status"));
            }
            if (!approved) {
                report.add(customer + " · recusado");             // e a reserva fica lá
                continue;
            }
            long cents = total.movePointRight(2).longValueExact();
            String id = db.insertOrder(customer, cents);
            mail.send(f[1], "Pedido " + id + " confirmado: " + brl(cents));
            report.add(customer + " · " + id + " · " + brl(cents));
        }
        return report;
    }
}
