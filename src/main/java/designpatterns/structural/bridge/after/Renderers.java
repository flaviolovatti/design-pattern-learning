package designpatterns.structural.bridge.after;

import java.util.List;
import java.util.stream.Collectors;

/** Os implementadores concretos. O escape de HTML existe uma vez, aqui, e vale para todo relatório. */
public final class Renderers {

    private Renderers() {
    }

    public static final class Csv implements Renderer {
        public String name() { return "CSV"; }
        public void heading(StringBuilder out, String text) { out.append("# ").append(text).append('\n'); }
        public void paragraph(StringBuilder out, String text) { out.append("# ").append(text).append('\n'); }
        public void table(StringBuilder out, List<String> headers, List<List<String>> rows) {
            out.append(String.join(",", headers)).append('\n');
            for (List<String> r : rows) out.append(r.stream().map(Csv::quote).collect(Collectors.joining(","))).append('\n');
        }
        static String quote(String s) {
            return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
        }
    }

    public static final class Html implements Renderer {
        public String name() { return "HTML"; }
        public void heading(StringBuilder out, String text) { out.append("<h1>").append(esc(text)).append("</h1>"); }
        public void paragraph(StringBuilder out, String text) { out.append("<p>").append(esc(text)).append("</p>"); }
        public void table(StringBuilder out, List<String> headers, List<List<String>> rows) {
            out.append("<table><tr>");
            headers.forEach(h -> out.append("<th>").append(esc(h)).append("</th>"));
            out.append("</tr>");
            for (List<String> r : rows) {
                out.append("<tr>");
                r.forEach(c -> out.append("<td>").append(esc(c)).append("</td>"));
                out.append("</tr>");
            }
            out.append("</table>");
        }
        static String esc(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
        }
    }

    /** O formato novo: um arquivo, e os dois relatórios já saem em Markdown. */
    public static final class Markdown implements Renderer {
        public String name() { return "Markdown"; }
        public void heading(StringBuilder out, String text) { out.append("## ").append(text).append("\n\n"); }
        public void paragraph(StringBuilder out, String text) { out.append(text).append("\n\n"); }
        public void table(StringBuilder out, List<String> headers, List<List<String>> rows) {
            out.append("| ").append(String.join(" | ", headers)).append(" |\n|");
            headers.forEach(h -> out.append("---|"));
            out.append('\n');
            for (List<String> r : rows) {
                out.append("| ").append(r.stream().map(c -> c.replace("|", "\\|")).collect(Collectors.joining(" | "))).append(" |\n");
            }
        }
    }
}
