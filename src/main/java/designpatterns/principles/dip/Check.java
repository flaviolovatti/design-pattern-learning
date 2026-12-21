package designpatterns.principles.dip;

/** Uma verificação de teste: nome, se passou e o que aconteceu. */
public record Check(String name, boolean ok, String detail) {
}
