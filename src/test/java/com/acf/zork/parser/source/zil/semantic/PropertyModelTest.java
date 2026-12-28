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

class PropertyModelTest {
    @Test void orderedValuesPreserveSourceAndImmutability() {
        var l=list("(SIZE 1 2 1)");
        var operands=new ArrayList<SemanticExpression>();
        for(var n:l.children().subList(1,l.children().size())) operands.add(new LiteralExpression(provenance(n),(AtomNode)n));
        var snapshot = new PropertyOccurrence((AtomNode)l.children().getFirst(),operands,provenance(l),l);
        operands.clear();
        assertEquals(List.of("1","2","1"),snapshot.expressions().stream().map(e -> ((LiteralExpression)e).sourceNode().token().lexeme()).toList());
        assertSame(l,snapshot.sourceNode());
        assertSame(l.children().getFirst(),snapshot.nameNode());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.expressions().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.expressions().set(0,snapshot.expressions().getLast()));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.expressions().reversed().clear());
        assertEquals(snapshot,new PropertyOccurrence(snapshot.nameNode(),snapshot.expressions(),provenance(l),l));
    }

    @ParameterizedTest @ValueSource(strings={"(X)","(unclassified)","(X-Y)","(x)","(X? )"})
    void zeroOperandsAndUnknownPropertyNamesAreRetained(String text) {
        var l=list(text);
        var head=(AtomNode)l.children().getFirst();
        var p=new PropertyOccurrence(head,List.of(),provenance(l),l);
        assertEquals(head.token().lexeme(),p.name().value());
        assertTrue(p.expressions().isEmpty());
    }

    @ParameterizedTest @ValueSource(strings={"(42)","(\"name\")","(!\\A)"})
    void propertyNameMustBeSymbolAtom(String text) {
        var l=list(text);
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence((AtomNode)l.children().getFirst(),List.of(),provenance(l),l));
    }

    @Test void nullArgumentsAndElementsRejected() {
        var l=list("(P 1)");
        var name=(AtomNode)l.children().getFirst();
        assertThrows(NullPointerException.class, () -> new PropertyOccurrence(null,List.of(),provenance(l),l));
        assertThrows(NullPointerException.class, () -> new PropertyOccurrence(name,null,provenance(l),l));
        assertThrows(NullPointerException.class, () -> new PropertyOccurrence(name,List.of(),null,l));
        assertThrows(NullPointerException.class, () -> new PropertyOccurrence(name,List.of(),provenance(l),null));
        assertThrows(NullPointerException.class, () -> new PropertyOccurrence(name,Arrays.asList((SemanticExpression)null),provenance(l),l));
    }

    @Test void operandOrderAndIdentityEnforced() {
        var l=list("(P 1 2)");
        var name=(AtomNode)l.children().getFirst();
        var a=(AtomNode)l.children().get(1);
        var b=(AtomNode)l.children().get(2);
        var one=new LiteralExpression(provenance(a),a);
        var two=new LiteralExpression(provenance(b),b);
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(name,List.of(two,one),provenance(l),l));
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(name,List.of(one,one),provenance(l),l));
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(name,List.of(new LiteralExpression(SourceProvenance.of(1,a),a)),provenance(l),l));
        var forged=new AtomNode(new Token(TokenType.INTEGER,"9",a.span()));
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(name,List.of(new LiteralExpression(provenance(forged),forged)),provenance(l),l));
    }

    @Test void nameAndPropertySpansMustBeOriginal() {
        var list=list("(P 1)");
        var name=(AtomNode)list.children().getFirst();
        var fake=new AtomNode(new Token(TokenType.SYMBOL,"Q",name.span()));
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(fake,List.of(),provenance(list),list));
        assertThrows(IllegalArgumentException.class, () -> new PropertyOccurrence(name,List.of(),provenance(node("Q")),list));
    }
}
