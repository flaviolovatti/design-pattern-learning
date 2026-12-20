package designpatterns.behavioral.templatemethod;

/** Um arquivo enviado por um fornecedor: quem mandou e o conteúdo bruto, linha a linha. */
public record Feed(String supplier, String content) {
}
