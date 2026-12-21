package designpatterns.principles.dip;

/**
 * Cliente HTTP dos Correios, de mentira: 850 ms por cotação e, a cada 4 requisições,
 * uma que estoura o timeout de 3 s. Quem usa não escolhe quando a falha acontece.
 */
public final class CorreiosHttpClient {

    public record Resposta(long valorCentavos, int prazoDias) { }

    public static final class CorreiosTimeout extends Exception {
        private static final long serialVersionUID = 1L;

        public CorreiosTimeout(String msg) {
            super(msg);
        }
    }

    private static int requests;

    private final String url;

    public CorreiosHttpClient(String url, String token) {
        this.url = url;
    }

    public Resposta cotar(String cepDestino, int pesoGramas) throws CorreiosTimeout {
        requests++;
        if (requests % 4 == 0) {
            Network.spend(3_000);
            throw new CorreiosTimeout("timeout de 3 s em " + url + " (requisição #" + requests + ")");
        }
        Network.spend(850);
        return new Resposta(1_890 + (pesoGramas / 100) * 120L, 3);
    }

    public static int requests() {
        return requests;
    }

    public static void resetCounter() {
        requests = 0;
    }
}
