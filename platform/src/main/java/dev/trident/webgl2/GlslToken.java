package dev.trident.webgl2;

import com.mojang.renderpearl.util.ShaderCompileException;
import java.util.ArrayList;
import java.util.List;

final class GlslToken {
    enum Kind {
        IDENT,
        NUMBER,
        PUNCT,
        EOF
    }

    final Kind kind;
    final String text;

    GlslToken(final Kind kind, final String text) {
        this.kind = kind;
        this.text = text;
    }

    boolean is(final String value) {
        return text.equals(value);
    }

    @Override
    public String toString() {
        return text;
    }

    private static final String[] MULTI_PUNCT = {
        "<<=", ">>=", "++", "--", "<<", ">>", "<=", ">=", "==", "!=", "&&", "||", "^^",
        "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^="
    };

    static List<GlslToken> tokenize(final String source) throws ShaderCompileException {
        List<GlslToken> tokens = new ArrayList<>();
        int i = 0;
        int length = source.length();
        while (i < length) {
            char c = source.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '/' && i + 1 < length && source.charAt(i + 1) == '/') {
                i += 2;
                while (i < length && source.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < length && source.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < length && !(source.charAt(i) == '*' && source.charAt(i + 1) == '/')) {
                    i++;
                }
                i = Math.min(length, i + 2);
                continue;
            }
            if (c == '#') {
                throw new ShaderCompileException("Preprocessor directive survived into GLSL ES rewriter: "
                    + source.substring(i, Math.min(length, source.indexOf('\n', i) < 0 ? length : source.indexOf('\n', i))));
            }
            if (Character.isLetter(c) || c == '_') {
                int start = i++;
                while (i < length) {
                    char next = source.charAt(i);
                    if (!Character.isLetterOrDigit(next) && next != '_') {
                        break;
                    }
                    i++;
                }
                tokens.add(new GlslToken(Kind.IDENT, source.substring(start, i)));
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && i + 1 < length && Character.isDigit(source.charAt(i + 1)))) {
                int start = i;
                boolean hex = c == '0' && i + 1 < length && (source.charAt(i + 1) == 'x' || source.charAt(i + 1) == 'X');
                if (hex) {
                    i += 2;
                    while (i < length && isHexDigit(source.charAt(i))) {
                        i++;
                    }
                } else {
                    while (i < length && Character.isDigit(source.charAt(i))) {
                        i++;
                    }
                    if (i < length && source.charAt(i) == '.') {
                        i++;
                        while (i < length && Character.isDigit(source.charAt(i))) {
                            i++;
                        }
                    }
                    if (i < length && (source.charAt(i) == 'e' || source.charAt(i) == 'E')) {
                        int exp = i + 1;
                        if (exp < length && (source.charAt(exp) == '+' || source.charAt(exp) == '-')) {
                            exp++;
                        }
                        if (exp < length && Character.isDigit(source.charAt(exp))) {
                            i = exp;
                            while (i < length && Character.isDigit(source.charAt(i))) {
                                i++;
                            }
                        }
                    }
                }
                if (i < length) {
                    char suffix = source.charAt(i);
                    if (suffix == 'u' || suffix == 'U' || suffix == 'f' || suffix == 'F'
                        || suffix == 'l' || suffix == 'L') {
                        i++;
                        if (i < length && (source.charAt(i) == 'f' || source.charAt(i) == 'F'
                            || source.charAt(i) == 'u' || source.charAt(i) == 'U')) {
                            i++;
                        }
                    }
                }
                tokens.add(new GlslToken(Kind.NUMBER, source.substring(start, i)));
                continue;
            }
            String matched = null;
            for (String op : MULTI_PUNCT) {
                if (source.startsWith(op, i)) {
                    matched = op;
                    break;
                }
            }
            if (matched != null) {
                tokens.add(new GlslToken(Kind.PUNCT, matched));
                i += matched.length();
            } else {
                tokens.add(new GlslToken(Kind.PUNCT, String.valueOf(c)));
                i++;
            }
        }
        tokens.add(new GlslToken(Kind.EOF, "<eof>"));
        return tokens;
    }

    private static boolean isHexDigit(final char c) {
        return Character.isDigit(c) || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }
}
