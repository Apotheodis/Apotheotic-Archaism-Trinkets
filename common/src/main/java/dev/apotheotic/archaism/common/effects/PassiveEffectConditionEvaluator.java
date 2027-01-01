package dev.apotheotic.archaism.common.effects;

import java.util.Collection;
import java.util.Objects;

/**
 * Evaluates the deliberately small expression language used by the source
 * passiveEffects.js conditions. The parser supports literals, property paths,
 * includes(), comparisons, !, &&, ||, and grouping parentheses. It never
 * evaluates JavaScript or invokes methods on runtime game objects.
 */
public final class PassiveEffectConditionEvaluator {
    private PassiveEffectConditionEvaluator() {}

    public static boolean evaluate(String expression, SourceValueResolver resolver) {
        Objects.requireNonNull(expression, "expression");
        Objects.requireNonNull(resolver, "resolver");
        Parser parser = new Parser(expression, resolver);
        Object value = parser.parseExpression(true);
        parser.requireEnd();
        return truthy(value);
    }

    private static boolean truthy(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean bool) return bool;
        if (value instanceof Number number) return number.doubleValue() != 0.0;
        if (value instanceof String string) return !string.isEmpty();
        return true;
    }

    private static boolean equal(Object left, Object right) {
        if (left == right) return true;
        if (left == null || right == null) return false;
        if (left instanceof Number l && right instanceof Number r) {
            return Double.compare(l.doubleValue(), r.doubleValue()) == 0;
        }
        return left.equals(right);
    }

    private static int compare(Object left, Object right) {
        if (left instanceof Number l && right instanceof Number r) {
            return Double.compare(l.doubleValue(), r.doubleValue());
        }
        if (left instanceof String l && right instanceof String r) {
            return l.compareTo(r);
        }
        throw new IllegalArgumentException("Cannot order source condition values: "
                + describe(left) + " and " + describe(right));
    }

    private static String describe(Object value) {
        return value == null ? "null" : value.getClass().getSimpleName() + "(" + value + ")";
    }

    private static final class Parser {
        private final String source;
        private final SourceValueResolver resolver;
        private int cursor;

        private Parser(String source, SourceValueResolver resolver) {
            this.source = source;
            this.resolver = resolver;
        }

        private Object parseExpression(boolean evaluate) {
            return parseOr(evaluate);
        }

        private Object parseOr(boolean evaluate) {
            Object value = parseAnd(evaluate);
            while (consume("||")) {
                // Parse skipped branches for syntax, but do not resolve runtime paths.
                boolean evaluateRight = evaluate && !truthy(value);
                Object right = parseAnd(evaluateRight);
                value = evaluate && (truthy(value) || truthy(right));
            }
            return value;
        }

        private Object parseAnd(boolean evaluate) {
            Object value = parseComparison(evaluate);
            while (consume("&&")) {
                boolean evaluateRight = evaluate && truthy(value);
                Object right = parseComparison(evaluateRight);
                value = evaluate && truthy(value) && truthy(right);
            }
            return value;
        }

        private Object parseComparison(boolean evaluate) {
            Object left = parseUnary(evaluate);
            String operator = consumeComparison();
            if (operator == null) return evaluate ? left : Boolean.FALSE;
            Object right = parseUnary(evaluate);
            if (!evaluate) return Boolean.FALSE;
            // Match JavaScript null/undefined equality and relational semantics without
            // coercing arbitrary game objects or executing scripts.
            if (left == null || right == null) {
                return switch (operator) {
                    case "==", "===" -> left == null && right == null;
                    case "!=", "!==" -> (left == null) != (right == null);
                    default -> false;
                };
            }
            return switch (operator) {
                case "==", "===" -> equal(left, right);
                case "!=", "!==" -> !equal(left, right);
                case ">" -> compare(left, right) > 0;
                case ">=" -> compare(left, right) >= 0;
                case "<" -> compare(left, right) < 0;
                case "<=" -> compare(left, right) <= 0;
                default -> throw error("Unsupported comparison operator " + operator);
            };
        }

        private Object parseUnary(boolean evaluate) {
            if (consume("!")) {
                Object value = parseUnary(evaluate);
                return evaluate && !truthy(value);
            }
            if (consume("(")) {
                Object value = parseExpression(evaluate);
                if (!consume(")")) throw error("Expected ')'");
                return value;
            }
            return parseValue(evaluate);
        }

        private Object parseValue(boolean evaluate) {
            skipWhitespace();
            if (atEnd()) throw error("Expected a value");

            char first = source.charAt(cursor);
            if (first == '\'' || first == '"') return parseString();
            String token = readPathToken();
            if (token.isEmpty()) throw error("Expected a value");

            if (token.equals("true")) return Boolean.TRUE;
            if (token.equals("false")) return Boolean.FALSE;
            if (token.equals("null") || token.equals("undefined")) return null;
            if (token.matches("-?(?:\\d+\\.?\\d*|\\.\\d+)")) {
                return Double.parseDouble(token);
            }

            IncludesCall includes = IncludesCall.parse(token);
            if (includes != null) {
                if (!evaluate) return Boolean.FALSE;
                Object target = resolve(includes.path());
                if (target == null) return false;
                if (target instanceof CharSequence sequence) {
                    return sequence.toString().contains(includes.argument());
                }
                if (target instanceof Collection<?> collection) {
                    return collection.contains(includes.argument());
                }
                return false;
            }
            return evaluate ? resolve(token) : null;
        }

        private Object resolve(String path) {
            try {
                return resolver.resolve(path);
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Failed to resolve Bedrock condition path '"
                        + path + "' in expression: " + source, exception);
            }
        }

        private String readPathToken() {
            int start = cursor;
            int callDepth = 0;
            char quote = 0;
            boolean escaped = false;
            while (!atEnd()) {
                char current = source.charAt(cursor);
                if (quote != 0) {
                    if (escaped) escaped = false;
                    else if (current == '\\') escaped = true;
                    else if (current == quote) quote = 0;
                    cursor++;
                    continue;
                }
                if (current == '\'' || current == '"') {
                    quote = current;
                    cursor++;
                    continue;
                }
                if (current == '(') {
                    callDepth++;
                    cursor++;
                    continue;
                }
                if (current == ')') {
                    if (callDepth == 0) break;
                    callDepth--;
                    cursor++;
                    continue;
                }
                if (callDepth == 0) {
                    if (Character.isWhitespace(current) || startsWith("&&") || startsWith("||")
                            || startsWith("==") || startsWith("!=") || startsWith(">=")
                            || startsWith("<=") || current == '>' || current == '<') {
                        break;
                    }
                }
                cursor++;
            }
            if (quote != 0 || callDepth != 0) throw error("Unclosed string or call in value path");
            return source.substring(start, cursor).trim();
        }

        private String parseString() {
            char quote = source.charAt(cursor++);
            StringBuilder result = new StringBuilder();
            boolean escaped = false;
            while (!atEnd()) {
                char current = source.charAt(cursor++);
                if (escaped) {
                    result.append(switch (current) {
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        default -> current;
                    });
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == quote) {
                    return result.toString();
                } else {
                    result.append(current);
                }
            }
            throw error("Unclosed string literal");
        }

        private String consumeComparison() {
            skipWhitespace();
            for (String operator : new String[]{"===", "!==", ">=", "<=", "==", "!=", ">", "<"}) {
                if (startsWith(operator)) {
                    cursor += operator.length();
                    return operator;
                }
            }
            return null;
        }

        private boolean consume(String token) {
            skipWhitespace();
            if (!startsWith(token)) return false;
            if (token.equals("!") && startsWith("!=")) return false;
            cursor += token.length();
            return true;
        }

        private boolean startsWith(String token) {
            return source.startsWith(token, cursor);
        }

        private void requireEnd() {
            skipWhitespace();
            if (!atEnd()) throw error("Unexpected token near '" + source.substring(cursor) + "'");
        }

        private void skipWhitespace() {
            while (!atEnd() && Character.isWhitespace(source.charAt(cursor))) cursor++;
        }

        private boolean atEnd() {
            return cursor >= source.length();
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at offset " + cursor + " in: " + source);
        }
    }

    private record IncludesCall(String path, String argument) {
        private static IncludesCall parse(String token) {
            int marker = token.lastIndexOf(".includes(");
            int markerLength = ".includes(".length();
            if (marker < 0) {
                marker = token.lastIndexOf("?.includes(");
                markerLength = "?.includes(".length();
            }
            if (marker < 0 || !token.endsWith(")")) return null;
            String argument = token.substring(marker + markerLength, token.length() - 1).trim();
            if (argument.length() < 2) return null;
            char quote = argument.charAt(0);
            if ((quote != '\'' && quote != '"') || argument.charAt(argument.length() - 1) != quote) return null;
            String path = token.substring(0, marker);
            if (path.endsWith("?")) path = path.substring(0, path.length() - 1);
            return new IncludesCall(path, argument.substring(1, argument.length() - 1));
        }
    }
}
