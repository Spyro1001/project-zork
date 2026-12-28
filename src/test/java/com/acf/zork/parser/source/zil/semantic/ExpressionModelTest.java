package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.syntax.*;
import com.acf.zork.parser.source.zil.lexer.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class ExpressionModelTest {
    static Stream<Arguments> expressions() {
        return Stream.of(Arguments.of("\"a string\"",ExpressionKind.STRING_LITERAL),
                Arguments.of("42",ExpressionKind.INTEGER_LITERAL),
                Arguments.of("-9999999999999999999999999",ExpressionKind.INTEGER_LITERAL),
                Arguments.of("!\\A",ExpressionKind.CHARACTER_LITERAL),
                Arguments.of("SENSOR",ExpressionKind.SYMBOLIC_IDENTIFIER),
                Arguments.of(",SENSOR",ExpressionKind.GLOBAL_VALUE),
                Arguments.of(".SENSOR",ExpressionKind.LOCAL_VALUE),
                Arguments.of(",<OTHER>",ExpressionKind.GLOBAL_VALUE),
                Arguments.of("'SENSOR",ExpressionKind.QUOTED_DATA),
                Arguments.of("<QUOTE SENSOR>",ExpressionKind.QUOTED_DATA),
                Arguments.of("<+ 1 2>",ExpressionKind.COMPUTED),
                Arguments.of("(A B)",ExpressionKind.STRUCTURED),
                Arguments.of("#TYPE SENSOR",ExpressionKind.TYPE_DESIGNATED),
                Arguments.of("%<OTHER>",ExpressionKind.REQUIRES_REVIEW),
                Arguments.of("%%<OTHER>",ExpressionKind.REQUIRES_REVIEW),
                Arguments.of("!,SENSOR",ExpressionKind.REQUIRES_REVIEW));
    }

    static SemanticExpression annotate(ExpressionKind kind, SourceProvenance p, SyntaxNode n) {
        return switch(kind) {
            case STRING_LITERAL, INTEGER_LITERAL, CHARACTER_LITERAL -> new LiteralExpression(p,(AtomNode)n);
            case SYMBOLIC_IDENTIFIER, GLOBAL_VALUE, LOCAL_VALUE -> new SymbolicExpression(p,n);
            case QUOTED_DATA -> new QuotedExpression(p,n);
            case COMPUTED -> new ComputedExpression(p,(FormNode)n);
            case STRUCTURED -> new StructuredExpression(p,(ListNode)n);
            case TYPE_DESIGNATED -> new TypeDesignatedExpression(p,(TypedNode)n);
            case REQUIRES_REVIEW -> new ReviewRequiredExpression(p,n,"unsupported representation");
        };
    }

    @ParameterizedTest @MethodSource("expressions")
    void retainsEveryApprovedCategory(String text, ExpressionKind kind) {
        var n = node(text);
        var p = SourceProvenance.of(7,n);
        var e = annotate(kind,p,n);
        assertSame(n,e.sourceNode());
        assertSame(p,e.provenance());
        assertEquals(kind,e.kind());
        var other = annotate(kind,SourceProvenance.of(7,node(text)),node(text));
        assertEquals(e,other);
        assertEquals(e.hashCode(),other.hashCode());
    }

    @ParameterizedTest @MethodSource("expressions")
    void rejectsMismatchedProvenance(String text, ExpressionKind kind) {
        var n = node(text);
        var mismatch = new SourceProvenance(0,span("other.zil",0,n.span().length()));
        assertThrows(IllegalArgumentException.class, () -> annotate(kind,mismatch,n));
    }

    @ParameterizedTest @MethodSource("expressions")
    void rejectsNullProvenance(String text, ExpressionKind kind) {
        var n=node(text);
        assertThrows(NullPointerException.class, () -> annotate(kind,null,n));
    }

    @ParameterizedTest @MethodSource("expressions")
    void rejectsNullSourceNode(String text, ExpressionKind kind) {
        assertThrows(NullPointerException.class, () -> annotate(kind,provenance(node(text)),null));
    }

    @ParameterizedTest @ValueSource(strings={"42","\"text\"","!\\A","<COMPUTE>","(A)", "'A", "%A",";A","#TYPE A","!,A"})
    void nonSymbolicSyntaxCannotBecomeSymbolicAnnotation(String text) {
        var n=node(text);
        assertThrows(IllegalArgumentException.class, () -> new SymbolicExpression(provenance(n),n));
    }

    @Test void symbolCannotBecomeLiteral() {
        var n=atom("A");
        assertThrows(IllegalArgumentException.class, () -> new LiteralExpression(provenance(n),n));
    }

    @ParameterizedTest @ValueSource(strings={"A","42","(A)",",A",".A","%A",";A","#TYPE A","!,A"})
    void nonQuotationShapeRejected(String text) {
        var n=node(text);
        assertThrows(IllegalArgumentException.class, () -> new QuotedExpression(provenance(n),n));
    }

    @ParameterizedTest @ValueSource(strings={""," ","\t","\n"})
    void reviewReasonMustBeMeaningful(String reason) {
        var n=node("%A");
        assertThrows(IllegalArgumentException.class, () -> new ReviewRequiredExpression(provenance(n),n,reason));
    }

    @Test void reviewReasonCannotBeNull() {
        var n=node("%A");
        assertThrows(NullPointerException.class, () -> new ReviewRequiredExpression(provenance(n),n,null));
    }

    @ParameterizedTest @ValueSource(strings={"A",",A",".A","a",",a",".a"})
    void exactNameFromSymbolicShape(String text) {
        var n=node(text);
        var e=new SymbolicExpression(provenance(n),n);
        assertEquals(new SymbolName(text.replace(",","").replace(".","")),e.exactName().orElseThrow());
    }

    @ParameterizedTest @ValueSource(strings={",<OTHER>",".(A)",",42"," ,\"text\""})
    void complexValueHasNoSyntheticName(String text) {
        var n=node(text);
        assertTrue(new SymbolicExpression(provenance(n),n).exactName().isEmpty());
    }

    @Test void computedExpressionRetainsOriginalUnexecutedForm() {
        var n=form("<+ 1 2>");
        var e=new ComputedExpression(provenance(n),n);
        assertEquals(3,e.sourceNode().children().size());
        assertSame(n,e.sourceNode());
        assertNotEquals(ExpressionKind.INTEGER_LITERAL,e.kind());
    }

    @Test void hugeLiteralRetainsExactLexemeInsteadOfNumericConversion() {
        var spelling="1".repeat(300);
        var atom=atom(spelling);
        assertEquals(spelling,new LiteralExpression(provenance(atom),atom).sourceNode().token().lexeme());
    }
}
