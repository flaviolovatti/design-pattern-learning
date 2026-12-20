package designpatterns.behavioral.interpreter;

import java.util.ArrayList;
import java.util.List;

/**
 * Quebra a regra em tokens: palavras (campos, palavras-chave e números), textos entre aspas,
 * operadores, parênteses e vírgulas. Compartilhado pelos parsers do after e do modern.
 */
public final class Lexer {

    private Lexer() {
    }

    public enum Kind { WORD, STRING, OP, LPAREN, RPAREN, COMMA, END }

    public record Token(Kind kind, String text, int column) {
        public boolean isWord(String w) {
            return kind == Kind.WORD && text.equals(w);
        }

        public boolean isNumber() {
            return kind == Kind.WORD && Character.isDigit(text.charAt(0));
        }
    }

    public static List<Token> tokenize(String src) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            int col = i + 1;
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '(') {
                out.add(new Token(Kind.LPAREN, "(", col));
                i++;
            } else if (c == ')') {
                out.add(new Token(Kind.RPAREN, ")", col));
                i++;
            } else if (c == ',') {
                out.add(new Token(Kind.COMMA, ",", col));
                i++;
            } else if (c == '"') {
                int end = src.indexOf('"', i + 1);
                if (end < 0) {
                    throw new RuleSyntaxException("texto sem aspas de fechamento", col);
                }
                out.add(new Token(Kind.STRING, src.substring(i + 1, end), col));
                i = end + 1;
            } else if ("<>=!".indexOf(c) >= 0) {
                String two = i + 1 < src.length() ? src.substring(i, i + 2) : "";
                String op = two.equals(">=") || two.equals("<=") || two.equals("!=") ? two : String.valueOf(c);
                if (op.equals("!")) {
                    throw new RuleSyntaxException("'!' sozinho não é operador; use != ou não", col);
                }
                out.add(new Token(Kind.OP, op, col));
                i += op.length();
            } else if (Character.isLetterOrDigit(c) || c == '_') {
                int start = i;
                while (i < src.length() && wordChar(src, i, start)) {
                    i++;
                }
                out.add(new Token(Kind.WORD, src.substring(start, i), col));
            } else {
                throw new RuleSyntaxException("caractere inesperado '" + c + "'", col);
            }
        }
        out.add(new Token(Kind.END, "fim da regra", src.length() + 1));
        return out;
    }

    /** Letras, dígitos, _ e . fazem parte da palavra; a vírgula só entre dígitos de um número (1.299,90). */
    private static boolean wordChar(String s, int i, int start) {
        char c = s.charAt(i);
        if (Character.isLetterOrDigit(c) || c == '_' || c == '.') {
            return true;
        }
        return c == ',' && Character.isDigit(s.charAt(start)) && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1));
    }

    /** "300", "1.299,90" ou "299,90"; qualquer outra coisa que comece com dígito é erro. */
    public static double number(Token t) {
        if (!t.text().matches("\\d{1,3}(\\.\\d{3})+(,\\d+)?|\\d+(,\\d+)?")) {
            throw new RuleSyntaxException("número inválido '" + t.text() + "'", t.column());
        }
        return Double.parseDouble(t.text().replace(".", "").replace(',', '.'));
    }

    public static String format(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", d);
    }
}
