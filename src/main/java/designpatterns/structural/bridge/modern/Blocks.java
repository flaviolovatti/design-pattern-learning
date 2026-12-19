package designpatterns.structural.bridge.modern;

import designpatterns.structural.bridge.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * MODERNO: a ponte vira uma representação intermediária. O relatório não chama o renderer;
 * ele devolve uma lista de blocos selados (dados), e cada formato é uma função de blocos para texto.
 *
 * <p>Ganhos: relatórios ficam testáveis sem formato nenhum (compara-se a lista de blocos), e o mesmo
 * documento pode ser renderizado várias vezes. Um bloco novo (Image) quebra a compilação em todo renderer
 * que ainda não o trata. É a arquitetura dos compiladores (AST → backends) e de ferramentas como Pandoc.
 */
public final class Blocks {

    private Blocks() {
    }

    public sealed interface Block {
        record Heading(String text) implements Block { }
        record Paragraph(String text) implements Block { }
        record Table(List<String> headers, List<List<String>> rows) implements Block { }
    }

    public static List<Block> inventory() {
        List<List<String>> rows = new ArrayList<>();
        for (Data.StockItem i : Data.STOCK) rows.add(List.of(i.sku(), i.name(), String.valueOf(i.units())));
        return List.of(new Block.Heading("Estoque"), new Block.Table(List.of("sku", "nome", "unidades"), rows),
                new Block.Paragraph(Data.STOCK.size() + " itens"));
    }

    public static final Function<List<Block>, String> MARKDOWN = blocks -> {
        StringBuilder out = new StringBuilder();
        for (Block b : blocks) {
            switch (b) {
                case Block.Heading(String t) -> out.append("## ").append(t).append("\n\n");
                case Block.Paragraph(String t) -> out.append(t).append("\n\n");
                case Block.Table(List<String> h, List<List<String>> rows) -> {
                    out.append("| ").append(String.join(" | ", h)).append(" |\n");
                    rows.forEach(r -> out.append("| ").append(String.join(" | ", r)).append(" |\n"));
                }
            }
        }
        return out.toString();
    };

    /** Um formato novo em poucas linhas: texto puro para o terminal. */
    public static final Function<List<Block>, String> PLAIN = blocks -> {
        StringBuilder out = new StringBuilder();
        for (Block b : blocks) {
            switch (b) {
                case Block.Heading(String t) -> out.append(t.toUpperCase()).append('\n');
                case Block.Paragraph(String t) -> out.append(t).append('\n');
                case Block.Table(List<String> h, List<List<String>> rows) ->
                        rows.forEach(r -> out.append("  ").append(String.join("  ·  ", r)).append('\n'));
            }
        }
        return out.toString();
    };
}
