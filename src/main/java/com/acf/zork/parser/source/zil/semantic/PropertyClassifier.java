package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.syntax.AtomNode;

import java.util.List;
import java.util.Optional;

import static com.acf.zork.parser.source.zil.semantic.ExpressionKind.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyDisposition.*;
import static com.acf.zork.parser.source.zil.semantic.PropertyRole.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;

/** Restricted property-role grammar. Index membership is not reference binding. */
final class PropertyClassifier {
    record Assessment(PropertyClassification classification, Optional<SemanticDiagnostic> finding) {}

    Assessment assess(AtomNode head, List<SemanticExpression> operands, SourceSpan span, SymbolIndex index) {
        var name = ModelInvariants.name(head);
        if (DeclarationShape.eligibility(head) == SymbolEligibility.REVIEW_REQUIRED) {
            return review(UNKNOWN, "Property identifier representation requires review", head.span());
        }
        boolean direction = index.group(new SymbolKey(SymbolDomain.DIRECTION, name)).isPresent();
        PropertyRole fixed = switch (name.value()) {
            case "DESC" -> DESCRIPTION;
            case "SIZE", "CAPACITY", "VALUE", "TVALUE" -> NUMERIC;
            case "ACTION" -> ACTION;
            case "IN" -> CONTAINMENT;
            case "FLAGS" -> FLAGS;
            case "SYNONYM", "ADJECTIVE" -> VOCABULARY;
            default -> UNKNOWN;
        };
        boolean readerDependent = operands.stream().anyMatch(e -> e.kind() == REQUIRES_REVIEW);
        if (direction && fixed != UNKNOWN && fixed != CONTAINMENT) {
            return review(fixed, "Property role conflicts with declared direction membership", head.span());
        }
        if (fixed == CONTAINMENT) {
            boolean directionMarker = marker(operands, 0, "TO") || marker(operands, 0, "PER");
            boolean bareContainer = operands.size() == 1 && operands.getFirst().kind() == SYMBOLIC_IDENTIFIER
                    && !directionMarker;
            if (direction && !bareContainer) return direction(operands, span, readerDependent);
            if (!direction && directionMarker) {
                return review(DIRECTIONAL, "Directional shape has no eligible direction declaration", head.span());
            }
        } else if (direction) {
            return direction(operands, span, readerDependent);
        }
        if (fixed == UNKNOWN) {
            if (index.group(new SymbolKey(SymbolDomain.PROPERTY_DEFAULT, name)).isPresent()) {
                return readerDependent ? expressionReview(DECLARED_DEFAULT) : supported(DECLARED_DEFAULT);
            }
            return review(UNKNOWN, "Unknown property role", head.span());
        }
        // Unsupported reader operations can affect shape/arity. Do not guess their expansion.
        if (readerDependent) return expressionReview(fixed);
        if (fixed == FLAGS || fixed == VOCABULARY) {
            if (operands.isEmpty()) return invalid(fixed, "Property requires at least one operand", span);
            return check(fixed, operands, java.util.Collections.nCopies(operands.size(), SYMBOLIC_IDENTIFIER));
        }
        if (operands.size() != 1) return invalid(fixed, "Property requires exactly one effective operand", span);
        var operand = operands.getFirst();
        if (fixed == NUMERIC && operand.kind() == INTEGER_LITERAL) return supported(fixed);
        if (fixed == ACTION && isNonReferenceActionOperand(operand)) return supported(fixed);
        return check(fixed, operands, List.of(fixed == DESCRIPTION ? STRING_LITERAL : SYMBOLIC_IDENTIFIER));
    }

    /** Exact literal syntax only; no numeric conversion or runtime interpretation. */
    static boolean isNonReferenceActionOperand(SemanticExpression expression) {
        return expression instanceof LiteralExpression literal
                && literal.kind() == INTEGER_LITERAL
                && literal.sourceNode().token().lexeme().equals("0");
    }

    private Assessment direction(List<SemanticExpression> operands, SourceSpan span, boolean readerDependent) {
        if (operands.isEmpty()) return invalid(DIRECTIONAL, "Directional property requires an operand", span);
        if (marker(operands, 0, "PER")) {
            if (readerDependent) return expressionReview(ROUTINE_DIRECTION);
            if (operands.size() != 2) return invalid(ROUTINE_DIRECTION, "PER requires exactly one routine operand", span);
            return check(ROUTINE_DIRECTION, operands.subList(1, 2), List.of(SYMBOLIC_IDENTIFIER));
        }
        if (marker(operands, 0, "TO")) {
            if (readerDependent) {
                var role = marker(operands, 2, "IF")
                        ? marker(operands, 4, "IS") ? OBJECT_STATE_DESTINATION : CONDITIONAL_DESTINATION
                        : DIRECT_DESTINATION;
                return expressionReview(role);
            }
            if (operands.size() < 2) return invalid(DIRECT_DESTINATION, "TO requires a destination", span);
            if (operands.size() == 2) {
                return check(DIRECT_DESTINATION, operands.subList(1, 2), List.of(SYMBOLIC_IDENTIFIER));
            }
            if (!marker(operands, 2, "IF")) {
                return review(DIRECT_DESTINATION, "Unsupported destination continuation", operands.get(2).provenance().span());
            }
            if (operands.size() < 4) return invalid(CONDITIONAL_DESTINATION, "IF requires a predicate", span);
            if (marker(operands, 4, "IS")) {
                if (operands.size() < 6) return invalid(OBJECT_STATE_DESTINATION, "IS requires a state", span);
                if (!marker(operands, 5, "OPEN")) {
                    return review(OBJECT_STATE_DESTINATION, "Unsupported object state", operands.get(5).provenance().span());
                }
                return conditional(OBJECT_STATE_DESTINATION, operands, 6, span);
            }
            return conditional(CONDITIONAL_DESTINATION, operands, 4, span);
        }
        if (readerDependent) return expressionReview(DIRECTIONAL);
        if (operands.size() == 1 && operands.getFirst().kind() == STRING_LITERAL) return supported(MESSAGE_DIRECTION);
        return review(DIRECTIONAL, "Unsupported directional property pattern", span);
    }

    private Assessment conditional(PropertyRole role, List<SemanticExpression> operands, int baseCount, SourceSpan span) {
        if (operands.size() > baseCount) {
            if (!marker(operands, baseCount, "ELSE")) {
                return review(role, "Unsupported conditional continuation", operands.get(baseCount).provenance().span());
            }
            if (operands.size() != baseCount + 2) return invalid(role, "ELSE requires exactly one message", span);
            return check(role, List.of(operands.get(1), operands.get(3), operands.get(baseCount + 1)),
                    List.of(SYMBOLIC_IDENTIFIER, SYMBOLIC_IDENTIFIER, STRING_LITERAL));
        }
        return check(role, List.of(operands.get(1), operands.get(3)),
                List.of(SYMBOLIC_IDENTIFIER, SYMBOLIC_IDENTIFIER));
    }

    /** A demonstrably wrong literal is invalid. Nonliteral representations whose
     * value/identity would need interpretation are retained for review. */
    private Assessment check(PropertyRole role, List<SemanticExpression> operands, List<ExpressionKind> expected) {
        Assessment firstReview = null;
        for (int i = 0; i < operands.size(); i++) {
            var expression = operands.get(i);
            var kind = expression.kind();
            if (kind == expected.get(i)) {
                if (kind == SYMBOLIC_IDENTIFIER && expression.sourceNode() instanceof AtomNode atom
                        && DeclarationShape.eligibility(atom) != SymbolEligibility.ORDINARY && firstReview == null) {
                    firstReview = review(role, "Operand identifier representation requires review", expression.provenance().span());
                }
            } else if (kind == INTEGER_LITERAL || kind == STRING_LITERAL || kind == CHARACTER_LITERAL) {
                return invalid(role, "Literal operand incompatible with supported property role", expression.provenance().span());
            } else if (firstReview == null) {
                firstReview = review(role, "Operand representation requires review", expression.provenance().span());
            }
        }
        return firstReview == null ? supported(role) : firstReview;
    }

    private static boolean marker(List<SemanticExpression> operands, int index, String spelling) {
        return index < operands.size() && operands.get(index) instanceof SymbolicExpression expression
                && expression.kind() == SYMBOLIC_IDENTIFIER
                && expression.exactName().filter(name -> name.value().equals(spelling)).isPresent();
    }

    private static Assessment supported(PropertyRole role) {
        return new Assessment(new PropertyClassification(role, SUPPORTED), Optional.empty());
    }

    /** The individual expression finding is already emitted by the pass. */
    private static Assessment expressionReview(PropertyRole role) {
        return new Assessment(new PropertyClassification(role, REVIEW_REQUIRED), Optional.empty());
    }

    private static Assessment review(PropertyRole role, String message, SourceSpan span) {
        return new Assessment(new PropertyClassification(role, REVIEW_REQUIRED),
                Optional.of(new SemanticDiagnostic(UNSUPPORTED_PROPERTY_FORM, message, span)));
    }

    private static Assessment invalid(PropertyRole role, String message, SourceSpan span) {
        return new Assessment(new PropertyClassification(role, INVALID),
                Optional.of(new SemanticDiagnostic(INVALID_PROPERTY_DECLARATION, message, span)));
    }
}
