package com.ram.pipeline.io;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A tiny parser for ONE flat JSON object per call, e.g. {"name":"Asha","score":91}.
 * Values may be strings, numbers, true, false or null. Nested objects and arrays are rejected.
 * Written by hand so the project has no external dependencies.
 */
final class FlatJsonParser {
    private final String text;
    private int pos;

    private FlatJsonParser(String text) {
        this.text = text;
    }

    static Map<String, String> parse(String line) {
        return new FlatJsonParser(line).parseObject();
    }

    private Map<String, String> parseObject() {
        Map<String, String> result = new LinkedHashMap<>();
        skipWhitespace();
        expect('{');
        skipWhitespace();
        if (peek() == '}') {
            pos++;
            ensureEnd();
            return result;
        }
        while (true) {
            skipWhitespace();
            String key = parseString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            result.put(key, parseValue());
            skipWhitespace();
            char c = next();
            if (c == ',') {
                continue;
            }
            if (c == '}') {
                break;
            }
            throw error("Expected ',' or '}'");
        }
        ensureEnd();
        return result;
    }

    private String parseValue() {
        char c = peek();
        if (c == '"') {
            return parseString();
        }
        if (c == '{' || c == '[') {
            throw error("Nested objects and arrays are not supported");
        }
        int start = pos;
        while (pos < text.length() && ",} \t".indexOf(text.charAt(pos)) < 0) {
            pos++;
        }
        String token = text.substring(start, pos);
        switch (token) {
            case "null":
                return "";
            case "true":
            case "false":
                return token;
            default:
                try {
                    Double.parseDouble(token);
                } catch (NumberFormatException e) {
                    throw error("Invalid value: " + token);
                }
                return token;
        }
    }

    private String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (pos >= text.length()) {
                throw error("Unterminated string");
            }
            char c = text.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            char esc = next();
            switch (esc) {
                case '"': sb.append('"'); break;
                case '\\': sb.append('\\'); break;
                case '/': sb.append('/'); break;
                case 'n': sb.append('\n'); break;
                case 't': sb.append('\t'); break;
                case 'r': sb.append('\r'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'u':
                    if (pos + 4 > text.length()) {
                        throw error("Incomplete unicode escape");
                    }
                    try {
                        sb.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                    } catch (NumberFormatException e) {
                        throw error("Invalid unicode escape");
                    }
                    pos += 4;
                    break;
                default:
                    throw error("Invalid escape: \\" + esc);
            }
        }
    }

    private void skipWhitespace() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
    }

    private char peek() {
        if (pos >= text.length()) {
            throw error("Unexpected end of line");
        }
        return text.charAt(pos);
    }

    private char next() {
        char c = peek();
        pos++;
        return c;
    }

    private void expect(char expected) {
        char c = next();
        if (c != expected) {
            throw error("Expected '" + expected + "' but found '" + c + "'");
        }
    }

    private void ensureEnd() {
        skipWhitespace();
        if (pos != text.length()) {
            throw error("Unexpected text after the closing brace");
        }
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException("Invalid JSON at position " + pos + ": " + message);
    }
}
