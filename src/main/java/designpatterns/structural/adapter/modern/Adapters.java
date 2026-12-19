package designpatterns.structural.adapter.modern;

import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * MODERNO: quando o alvo tem um método só, o adaptador é uma lambda ou uma referência a método.
 * A tradução continua existindo; ela só não precisa de uma classe com nome.
 */
public final class Adapters {

    private Adapters() {
    }

    /** O alvo do nosso domínio para cotação de frete, com um método. */
    @FunctionalInterface
    public interface FreightQuote {
        long cents(String cep, double kg);
    }

    /** Um "SDK" que devolve o preço em reais como texto, com vírgula. */
    public static final class TransportadoraApi {
        public String cotacao(double pesoKg, String cepDestino) {
            return String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", 30 + pesoKg * 1.75);
        }
    }

    /** O adaptador inteiro: inverte a ordem dos parâmetros e converte "47,50" em 4750 centavos. */
    public static FreightQuote adapt(TransportadoraApi api) {
        return (cep, kg) -> new java.math.BigDecimal(api.cotacao(kg, cep).replace(",", ".")).movePointRight(2).longValueExact();
    }

    /** Adaptador genérico de Supplier para Iterator: um gerador "infinito" visto como coleção iterável. */
    public static <T> Iterator<T> iteratorOf(Supplier<T> gen, int limit) {
        return new Iterator<>() {
            int n;
            public boolean hasNext() { return n < limit; }
            public T next() { n++; return gen.get(); }
        };
    }

    /** O JDK traz adaptadores prontos: Enumeration (API de 1996) ↔ Iterator, array ↔ List, Function ↔ Comparator. */
    public static List<String> jdkExamples(Enumeration<String> legacy) {
        List<String> fromEnumeration = java.util.Collections.list(legacy);
        Function<String, Integer> length = String::length;
        java.util.Comparator<String> byLength = java.util.Comparator.comparing(length);
        return fromEnumeration.stream().sorted(byLength).toList();
    }
}
