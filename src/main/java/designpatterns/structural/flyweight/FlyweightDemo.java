package designpatterns.structural.flyweight;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.structural.flyweight.after.Marker;
import designpatterns.structural.flyweight.after.MarkerStyle;
import designpatterns.structural.flyweight.modern.MarkerLayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Demo do Flyweight com 40.000 marcadores de entrega num mapa, em 4 cenários.
 * Acompanhe a saída junto com docs/structural/16-flyweight.html.
 * Os números de memória vêm do heap depois de System.gc(): são aproximados, mas a ordem de grandeza é estável.
 */
public class FlyweightDemo {

    static final int N = 40_000;
    static final String[] STATUSES = {"entregue", "atrasado", "em-rota", "pendente"};

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_mutableTrap();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: cada marcador com o seu ícone");
        Random rnd = new Random(42);
        long before = usedHeap();
        List<designpatterns.structural.flyweight.before.Marker> markers = new ArrayList<>(N);
        for (int i = 0; i < N; i++) markers.add(new designpatterns.structural.flyweight.before.Marker(lat(rnd), lon(rnd), STATUSES[rnd.nextInt(4)]));
        long used = usedHeap() - before;
        say("%,d marcadores → %,d ícones decodificados, ~%,d KB de heap (~%,d bytes por marcador)",
                N, designpatterns.structural.flyweight.before.Marker.iconsDecoded, used / 1024, used / N);
        say("Só existem 4 ícones diferentes. Os outros %,d são cópias.", N - 4);
        keep(markers);
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: estilo compartilhado (intrínseco) + posição no marcador (extrínseco)");
        Random rnd = new Random(42);
        long before = usedHeap();
        List<Marker> markers = new ArrayList<>(N);
        for (int i = 0; i < N; i++) markers.add(Marker.at(lat(rnd), lon(rnd), STATUSES[rnd.nextInt(4)]));
        long used = usedHeap() - before;
        Set<MarkerStyle> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
        markers.forEach(m -> distinct.add(m.style()));
        say("%,d marcadores → %d ícones decodificados, %d estilos distintos, ~%,d KB de heap (~%,d bytes por marcador)",
                N, MarkerStyle.iconsDecoded, distinct.size(), used / 1024, used / N);
        say("Desenhar o primeiro: %s", markers.getFirst().draw());
        keep(markers);
    }

    static void scenario3_mutableTrap() {
        title("Cenário 3 — A regra do flyweight: estado compartilhado tem de ser imutável");
        final class MutableStyle {
            String color;
            MutableStyle(String c) { color = c; }
        }
        MutableStyle shared = new MutableStyle("#C13838");
        List<MutableStyle> late = new ArrayList<>(Collections.nCopies(10_000, shared));
        late.get(0).color = "#7A3FB5";            // destacar UM marcador atrasado selecionado
        long recolored = late.stream().filter(s -> s.color.equals("#7A3FB5")).count();
        say("Mudar a cor de um marcador atrasado para destacá-lo: %,d marcadores mudaram de cor  💥", recolored);
        say("O destaque é estado do marcador (extrínseco), não do estilo. Ou vira um segundo flyweight: MarkerStyle.of(\"selecionado\").");
        say("MarkerStyle do pacote after não tem setter: o erro deixa de ser possível.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: enum como flyweight e arrays primitivos para o extrínseco");
        Random rnd = new Random(42);
        long before = usedHeap();
        MarkerLayer layer = new MarkerLayer(N);
        MarkerLayer.Status[] st = MarkerLayer.Status.values();
        for (int i = 0; i < N; i++) layer.add(lat(rnd), lon(rnd), st[rnd.nextInt(4)]);
        long used = usedHeap() - before;
        say("%,d marcadores → ~%,d KB de heap (~%,d bytes por marcador), zero objetos por marcador", N, used / 1024, used / N);
        say("Atrasados no centro de SP: %,d (consulta varrendo arrays, sem alocar nada)",
                layer.countInBox(-23.60, -23.50, -46.70, -46.60, MarkerLayer.Status.ATRASADO));
        say("Flyweights que o JDK já usa: Integer.valueOf (-128..127), Boolean.TRUE/FALSE, String.intern, constantes de enum.");
        keep(layer);
    }

    static double lat(Random r) { return -23.70 + r.nextDouble() * 0.30; }
    static double lon(Random r) { return -46.80 + r.nextDouble() * 0.30; }

    private static Object sink;

    private static void keep(Object o) {
        sink = o;          // mantém a estrutura viva até depois da medição
        sink = null;
    }

    private static long usedHeap() {
        Runtime rt = Runtime.getRuntime();
        for (int i = 0; i < 3; i++) {
            System.gc();
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return rt.totalMemory() - rt.freeMemory();
    }
}
