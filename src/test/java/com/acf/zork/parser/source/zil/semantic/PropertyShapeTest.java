package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.ListNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.semantic.PropertyFixtures.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyShapeTest {
    @TempDir Path root;

    static Stream<Arguments> malformed() {
        return Stream.of(Arguments.of("()", 10), Arguments.of("(;HEAD)",10),
                Arguments.of("(42 X)",11), Arguments.of("(\"NAME\" X)",11),
                Arguments.of("(!\\A X)",11), Arguments.of("((NAME) X)",11),
                Arguments.of("(<NAME> X)",11), Arguments.of("('NAME X)",11),
                Arguments.of("(,NAME X)",11), Arguments.of("(.NAME X)",11),
                Arguments.of("(#TYPE NAME X)",11), Arguments.of("42",10),
                Arguments.of("\"text\"",10), Arguments.of("NAME",10),
                Arguments.of("<COMPUTE>",10), Arguments.of("'NAME",10),
                Arguments.of("#TYPE NAME",10), Arguments.of(",NAME",10),
                Arguments.of("!\\A",10), Arguments.of("(;NOTE 42 X)",17));
    }

    @ParameterizedTest @MethodSource("malformed")
    void malformedStructureNotSpeculativelyClassified(String structure, int offset) throws Exception {
        var result = analyze(root,"<OBJECT A " + structure + " (SIZE 1)> <ROOM B (SIZE 2)>");
        assertFalse(result.successful());
        assertTrue(result.traversalComplete());
        assertEquals(3,result.propertyCandidatesExamined());
        assertEquals(1,result.malformedProperties());
        assertEquals(2,result.expressionsAnnotated());
        assertEquals(2,properties(result).size());
        assertEquals(1,result.semanticDiagnostics().size());
        assertEquals(INVALID_PROPERTY_DECLARATION,result.semanticDiagnostics().getFirst().code());
        assertEquals(offset,result.semanticDiagnostics().getFirst().span().start().offset());
        assertTrue(result.symbolIndex().isEmpty());
    }

    @ParameterizedTest @ValueSource(strings={"<ROOM A>", "<OBJECT A>", "<ROOM ;NOTE A ;(SIZE 2)>",
            "<OBJECT A ;() ;(42 BAD) ;<COMPUTE>>"})
    void emptyEffectiveBodyIsValid(String text) throws Exception {
        var result = analyze(root,text);
        assertTrue(result.successful());
        assertTrue(properties(result).isEmpty());
        assertEquals(0,result.propertyCandidatesExamined());
        assertEquals(0,result.expressionsAnnotated());
        assertTrue(result.semanticDiagnostics().isEmpty());
    }

    @Test void retainsRepeatedPropertiesAndEffectiveOperandsByIdentity() throws Exception {
        var result = analyze(root,"<OBJECT A ;(SIZE 0) (;OLD SIZE ;0 4) (SIZE 4) (CUST ;B X ;Y Z) (EMPTY)>");
        assertTrue(result.successful());
        var properties = properties(result);
        assertEquals(List.of("SIZE","SIZE","CUST","EMPTY"),properties.stream().map(p -> p.name().value()).toList());
        assertEquals(List.of(1,1,2,0),properties.stream().map(p -> p.expressions().size()).toList());
        assertNotEquals(properties.get(0).provenance(),properties.get(1).provenance());
        var sourceChildren = result.declarations().getFirst().sourceNode().children();
        assertEquals(4,result.propertyCandidatesExamined());
        assertEquals(4,result.expressionsAnnotated());
        assertEquals(2,result.semanticDiagnostics().size());
        assertSame(sourceChildren.get(3),properties.get(0).sourceNode());
        var list = (ListNode) sourceChildren.get(3);
        assertSame(list.children().get(1),properties.get(0).nameNode());
        assertSame(list.children().get(3),properties.get(0).expressions().getFirst().sourceNode());
        assertSame(sourceChildren.get(4),properties.get(1).sourceNode());
        assertEquals(List.of(ExpressionKind.SYMBOLIC_IDENTIFIER,ExpressionKind.SYMBOLIC_IDENTIFIER),
                properties.get(2).expressions().stream().map(SemanticExpression::kind).toList());
    }
}
