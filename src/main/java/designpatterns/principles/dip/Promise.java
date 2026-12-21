package designpatterns.principles.dip;

import java.time.LocalDate;

/** O que o checkout mostra: quando sai, quanto custa o frete e de onde veio o valor. */
public record Promise(LocalDate shipDate, boolean today, long freightCents, String source) {
}
