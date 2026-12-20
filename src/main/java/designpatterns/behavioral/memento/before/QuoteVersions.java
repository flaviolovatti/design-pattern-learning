package designpatterns.behavioral.memento.before;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ANTES: o histórico de versões, que lê e escreve os campos da cotação de fora.
 *
 * <p>Três problemas, cada um invisível até alguém restaurar uma versão:
 * <ul>
 *   <li>{@code new ArrayList<>(getLines())} copia a lista, mas não os itens. Os objetos {@link Line} são os
 *       mesmos da cotação: mudar a quantidade depois muda também a versão salva.</li>
 *   <li>O total é copiado como número. Se os itens restaurados não forem os mesmos, o total não bate.</li>
 *   <li>{@code approvedBy} foi criado depois desta classe, e ninguém lembrou de incluí-lo aqui.
 *       O histórico precisa conhecer cada campo da cotação, e o compilador não avisa quando falta um.</li>
 * </ul>
 */
public class QuoteVersions {

    record Version(List<Line> lines, int discountPct, long totalCents) {
    }

    private final Map<String, Version> versions = new LinkedHashMap<>();

    public void save(Quote q, String label) {
        versions.put(label, new Version(new ArrayList<>(q.getLines()), q.getDiscountPct(), q.getTotalCents()));
    }

    public void restore(Quote q, String label) {
        Version v = versions.get(label);
        q.setLines(new ArrayList<>(v.lines()));
        q.setDiscountPct(v.discountPct());
        q.setTotalCents(v.totalCents());
    }
}
