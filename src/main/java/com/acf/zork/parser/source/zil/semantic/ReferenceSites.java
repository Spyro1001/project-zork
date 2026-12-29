package com.acf.zork.parser.source.zil.semantic;

import java.util.List;

import static com.acf.zork.parser.source.zil.semantic.ExpressionKind.*;
import static com.acf.zork.parser.source.zil.semantic.SymbolDomain.*;

/** Reference positions supplied by the restricted classification contract.
 * Unknown value syntax is not a recursively evaluated expression language. */
final class ReferenceSites {
    @FunctionalInterface
    interface Visitor {
        /** Return false to stop immediately (a stage allowance was exhausted). */
        boolean visit(SymbolDomain domain, SemanticExpression expression, ExpressionKind requiredKind);
    }

    boolean visit(PropertyOccurrence property, Visitor visitor) {
        var operands = property.expressions();
        return switch (property.classification().role()) {
            case NUMERIC -> operands.size() == 1 && operands.getFirst().kind() != INTEGER_LITERAL
                    ? operand(operands, 0, CONSTANT, visitor) : true;
            case ACTION -> operands.size() != 1
                    || (property.classification().disposition() == PropertyDisposition.SUPPORTED
                        && PropertyClassifier.isNonReferenceActionOperand(operands.getFirst()))
                    || operand(operands, 0, ROUTINE, visitor);
            case CONTAINMENT -> operands.size() != 1 || operand(operands, 0, ENTITY, visitor);
            case DECLARED_DEFAULT -> head(property, PROPERTY_DEFAULT, visitor)
                    && explicitValues(operands, visitor);
            case UNKNOWN -> explicitValues(operands, visitor);
            case DIRECTIONAL, MESSAGE_DIRECTION -> head(property, DIRECTION, visitor);
            case DIRECT_DESTINATION -> head(property, DIRECTION, visitor)
                    && (!marker(operands, 0, "TO") || operand(operands, 1, ENTITY, visitor));
            case CONDITIONAL_DESTINATION -> head(property, DIRECTION, visitor)
                    && (!marker(operands, 0, "TO") || operand(operands, 1, ENTITY, visitor))
                    && (!marker(operands, 2, "IF") || operand(operands, 3, VARIABLE, visitor));
            case OBJECT_STATE_DESTINATION -> head(property, DIRECTION, visitor)
                    && (!marker(operands, 0, "TO") || operand(operands, 1, ENTITY, visitor))
                    && (!marker(operands, 2, "IF") || operand(operands, 3, ENTITY, visitor));
            case ROUTINE_DIRECTION -> head(property, DIRECTION, visitor)
                    && (!marker(operands, 0, "PER") || operand(operands, 1, ROUTINE, visitor));
            case DESCRIPTION, FLAGS, VOCABULARY -> true;
            case UNCLASSIFIED -> throw new IllegalArgumentException("Reference sites require classified properties");
        };
    }

    private static boolean head(PropertyOccurrence property, SymbolDomain domain, Visitor visitor) {
        var expression = new SymbolicExpression(SourceProvenance.of(property.provenance().expressionIndex(),
                property.nameNode()), property.nameNode());
        return visitor.visit(domain, expression, SYMBOLIC_IDENTIFIER);
    }

    private static boolean operand(List<SemanticExpression> operands, int position, SymbolDomain domain,
                                   Visitor visitor) {
        if (position >= operands.size()) return true;
        var expression = operands.get(position);
        // Literal and quoted data are not independently scanned. A known reference
        // slot with unsupported expression syntax retains that entire occurrence.
        return visitor.visit(domain, expression, SYMBOLIC_IDENTIFIER);
    }

    private static boolean marker(List<SemanticExpression> operands, int position, String spelling) {
        return position < operands.size() && operands.get(position) instanceof SymbolicExpression symbolic
                && symbolic.kind() == SYMBOLIC_IDENTIFIER
                && symbolic.exactName().filter(name -> name.value().equals(spelling)).isPresent();
    }

    private static boolean explicitValues(List<SemanticExpression> operands, Visitor visitor) {
        for (var expression : operands) {
            // A direct comma annotation identifies the global-value domain. A
            // local value has no modeled lookup domain; it stays an annotation.
            if (expression.kind() == GLOBAL_VALUE && !visitor.visit(VARIABLE, expression, GLOBAL_VALUE)) {
                return false;
            }
        }
        return true;
    }
}
