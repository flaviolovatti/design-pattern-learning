package designpatterns.structural.proxy;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.structural.proxy.after.LazyCatalog;
import designpatterns.structural.proxy.after.ProtectedCatalog;
import designpatterns.structural.proxy.before.Controllers;
import designpatterns.structural.proxy.modern.Proxies;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demo do Proxy com um catálogo remoto em 4 cenários.
 * Acompanhe a saída junto com docs/structural/12-proxy.html.
 */
public class ProxyDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_virtual();
        scenario3_protection();
        scenario4_dynamic();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: conexão ansiosa e permissão copiada");
        RemoteCatalog.connections = 0;
        long t = System.nanoTime();
        Controllers.WebController web = new Controllers.WebController();
        say("Subir o controller e responder o health check: %s em %d ms, %d conexão aberta (sem nenhum uso do catálogo)",
                web.health(), ms(t), RemoteCatalog.connections);
        say("Web, papel VIEWER, alterar preço: %s", web.changePrice("VIEWER", "CABO-02", 1));
        Controllers.NightlyRepricingJob job = new Controllers.NightlyRepricingJob();
        job.run("VIEWER");
        say("Job noturno, papel VIEWER, alterar preço: aceito → CABO-02 agora custa %d centavo  💥", job.catalog().find("CABO-02").cents());
        say("Conexões abertas: %d (uma por cliente que fez new RemoteCatalog())", RemoteCatalog.connections);
    }

    static void scenario2_virtual() {
        title("Cenário 2 — Proxy virtual: o real só nasce quando alguém precisa");
        RemoteCatalog.connections = 0;
        long t = System.nanoTime();
        LazyCatalog catalog = new LazyCatalog(RemoteCatalog::new);
        say("Criar o proxy: %d ms, conectado? %s", ms(t), catalog.isConnected());
        t = System.nanoTime();
        var p = catalog.find("FONE-01");
        say("Primeiro find(): %s em %d ms (conectou agora)", p.name(), ms(t));
        t = System.nanoTime();
        catalog.find("CABO-02");
        say("Segundo find():  %d ms (conexão já existe). Conexões abertas: %d", ms(t), RemoteCatalog.connections);
    }

    static void scenario3_protection() {
        title("Cenário 3 — Proxy de proteção: a regra viaja com o objeto");
        String[] role = {"VIEWER"};
        Catalog catalog = new ProtectedCatalog(new LazyCatalog(RemoteCatalog::new), () -> role[0]);
        say("Leitura como VIEWER: %s", catalog.find("CABO-02"));
        for (String r : List.of("VIEWER", "ADMIN")) {
            role[0] = r;
            try {
                catalog.updatePrice("CABO-02", 3_990);
                say("updatePrice como %-6s ✓ novo preço %d", r, catalog.find("CABO-02").cents());
            } catch (SecurityException e) {
                say("updatePrice como %-6s ✗ %s", r, e.getMessage());
            }
        }
        say("Web, job noturno, CLI: todos recebem o mesmo Catalog protegido. Não há o que esquecer de copiar.");
        say("Proxies compostos: Protected → Lazy → Remote. Cada camada controla uma coisa.");
    }

    static void scenario4_dynamic() {
        title("Cenário 4 — Moderno: proxy dinâmico do JDK, um handler para qualquer interface");
        List<String> log = new ArrayList<>();
        Catalog timed = Proxies.timed(Catalog.class, new LazyCatalog(RemoteCatalog::new), log::add);
        timed.find("FONE-01");
        timed.find("CABO-02");
        say("Classe do objeto recebido: %s", timed.getClass().getSimpleName());
        log.forEach(l -> say("  %s", l));

        section("A armadilha da autoinvocação (a mesma do @Transactional do Spring)");
        List<String> audit = new ArrayList<>();
        Proxies.OrderService svc = Proxies.audited(Proxies.OrderService.class, new Proxies.OrderServiceImpl(), audit::add);
        svc.place("PED-1");
        svc.placeAll(List.of("PED-2", "PED-3"));
        say("place(PED-1) chamado de fora e placeAll(PED-2, PED-3) que chama this.place():");
        audit.forEach(a -> say("  %s", a));
        say("PED-2 e PED-3 não foram auditados: this.place() chama o objeto real e não passa pelo proxy.");
        say("No Spring é o mesmo: um método @Transactional chamado de dentro da própria classe não abre transação.");
    }

    private static long ms(long t) {
        return (System.nanoTime() - t) / 1_000_000;
    }
}
