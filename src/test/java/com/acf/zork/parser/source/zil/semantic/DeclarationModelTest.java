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

class DeclarationModelTest {
    static Stream<Arguments> examples() {
        return Stream.of(Arguments.of(DeclarationKind.ROOM,"<ROOM SENSOR>"),
                Arguments.of(DeclarationKind.OBJECT,"<OBJECT SENSOR>"),
                Arguments.of(DeclarationKind.ROUTINE,"<ROUTINE SENSOR ()>"),
                Arguments.of(DeclarationKind.GLOBAL,"<GLOBAL SENSOR 42>"),
                Arguments.of(DeclarationKind.CONSTANT,"<CONSTANT SENSOR 42>"),
                Arguments.of(DeclarationKind.DIRECTIONS,"<DIRECTIONS SENSOR ABOVE>"),
                Arguments.of(DeclarationKind.PROPDEF,"<PROPDEF SENSOR 42>"));
    }

    @ParameterizedTest @MethodSource("examples")
    void acceptedHeadersRetainSource(DeclarationKind kind, String text) {
        var form = form(text);
        var decl = declaration(kind, form, 3);
        assertSame(form, decl.sourceNode());
        assertEquals(kind, decl.kind());
        assertEquals(3, decl.provenance().expressionIndex());
        assertEquals(kind.domain(), decl.symbols().getFirst().domain());
        assertEquals("SENSOR", decl.symbols().getFirst().name().value());
        assertSame(form.children().get(1), decl.symbols().getFirst().sourceNode());
        assertEquals(decl.id(), decl.symbols().getFirst().declarationId());
        assertEquals(kind == DeclarationKind.DIRECTIONS ? 2 : 1, decl.symbols().size());
        assertTrue(decl.properties().isEmpty());
    }

    @ParameterizedTest @MethodSource("examples")
    void emptyAcceptedSymbolListRejected(DeclarationKind kind, String text) {
        var decl = declaration(kind, text);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(decl.candidate(), List.of(), List.of()));
    }

    @ParameterizedTest @MethodSource("examples")
    void valueEqualityIndependentOfAllocatedNodes(DeclarationKind kind, String text) {
        var a = declaration(kind, text);
        var b = declaration(kind, text);
        assertNotSame(a.sourceNode(), b.sourceNode());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @ParameterizedTest @EnumSource(value=DeclarationContext.class, names={"ACTIVE_TOP_LEVEL"}, mode=EnumSource.Mode.EXCLUDE)
    void inactiveCandidatesNotAccepted(DeclarationContext context) {
        var f = form("<OBJECT SENSOR>");
        var c = new DeclarationCandidate(DeclarationKind.OBJECT, context, provenance(f), f);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(c, List.of(symbol(c,1,SymbolEligibility.ORDINARY)), List.of()));
    }

    @ParameterizedTest @EnumSource(value=DeclarationKind.class, names={"DIRECTIONS"}, mode=EnumSource.Mode.EXCLUDE)
    void namedHeaderCannotHaveTwoSymbols(DeclarationKind kind) {
        var f = form("<ANY FIRST SECOND>");
        var c = candidate(kind, f, 0);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(c,
                List.of(symbol(c,1,SymbolEligibility.ORDINARY),symbol(c,2,SymbolEligibility.ORDINARY)),List.of()));
    }

    @ParameterizedTest @EnumSource(value=SymbolDomain.class, names={"ENTITY"}, mode=EnumSource.Mode.EXCLUDE)
    void declarationRejectsWrongSymbolDomain(SymbolDomain domain) {
        var d = declaration(DeclarationKind.ROOM,"<ROOM A>");
        var s = new DeclaredSymbol(d.id(), domain, d.symbols().getFirst().sourceNode(), SymbolEligibility.ORDINARY);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),List.of(s),List.of()));
    }

    @Test void distinctDirectionMembersKeepDuplicates() {
        var d = declaration(DeclarationKind.DIRECTIONS, "<DIRECTIONS ABOVE ABOVE BELOW>");
        assertEquals(List.of("ABOVE","ABOVE","BELOW"), d.symbols().stream().map(s -> s.name().value()).toList());
        assertEquals(d.symbols().get(0).key(), d.symbols().get(1).key());
        assertNotEquals(d.symbols().get(0).provenance(), d.symbols().get(1).provenance());
        assertEquals(d.symbols().get(0).declarationId(), d.symbols().get(1).declarationId());
    }

    @Test void rejectsDuplicateMemberAndReversedOrder() {
        var d = declaration(DeclarationKind.DIRECTIONS, "<DIRECTIONS ABOVE BELOW>");
        var a = d.symbols().getFirst();
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),List.of(a,a),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),d.symbols().reversed(),List.of()));
    }

    @Test void rejectsSymbolWithDifferentOwner() {
        var f = form("<ROOM A>");
        var a = candidate(DeclarationKind.ROOM,f,0);
        var b = candidate(DeclarationKind.ROOM,f,1);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(a, List.of(symbol(b,1,SymbolEligibility.ORDINARY)), List.of()));
    }

    @ParameterizedTest @EnumSource(SymbolEligibility.class)
    void symbolEligibilityIsExplicit(SymbolEligibility eligibility) {
        var c = candidate(DeclarationKind.ROOM, form("<ROOM A>"),0);
        var s = symbol(c,1,eligibility);
        var d = new Declaration(c,List.of(s),List.of());
        assertEquals(eligibility,d.symbols().getFirst().eligibility());
    }

    @Test void symbolRejectsUnrelatedSpan() {
        var d = declaration(DeclarationKind.ROOM,"<ROOM A>");
        var foreign = (AtomNode) document(new SourcePath("foreign.zil"),"A").expressions().getFirst();
        assertThrows(IllegalArgumentException.class, () -> new DeclaredSymbol(d.id(),SymbolDomain.ENTITY,foreign,SymbolEligibility.ORDINARY));
    }

    @ParameterizedTest @ValueSource(strings={"42","\"text\"","!\\A"})
    void symbolRejectsLiteralAtom(String text) {
        var c = candidate(DeclarationKind.ROOM,form("<ROOM "+text+">"),0);
        var literal = (AtomNode) c.sourceNode().children().get(1);
        assertThrows(IllegalArgumentException.class, () -> new DeclaredSymbol(c.id(),SymbolDomain.ENTITY,literal,SymbolEligibility.ORDINARY));
    }

    @Test void symbolMustBeOriginalChild() {
        var d = declaration(DeclarationKind.ROOM,"<ROOM A>");
        var original = d.symbols().getFirst().sourceNode();
        var forged = new AtomNode(new Token(TokenType.SYMBOL,"B",original.span()));
        var symbol = new DeclaredSymbol(d.id(),SymbolDomain.ENTITY,forged,SymbolEligibility.ORDINARY);
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),List.of(symbol),List.of()));
    }

    @Test void symbolNullContracts() {
        var c = candidate(DeclarationKind.ROOM,form("<ROOM A>"),0);
        var atom = (AtomNode)c.sourceNode().children().get(1);
        assertThrows(NullPointerException.class, () -> new DeclaredSymbol(null,SymbolDomain.ENTITY,atom,SymbolEligibility.ORDINARY));
        assertThrows(NullPointerException.class, () -> new DeclaredSymbol(c.id(),null,atom,SymbolEligibility.ORDINARY));
        assertThrows(NullPointerException.class, () -> new DeclaredSymbol(c.id(),SymbolDomain.ENTITY,null,SymbolEligibility.ORDINARY));
        assertThrows(NullPointerException.class, () -> new DeclaredSymbol(c.id(),SymbolDomain.ENTITY,atom,null));
    }

    static PropertyOccurrence property(ListNode list, int index, List<SemanticExpression> operands) {
        return new PropertyOccurrence((AtomNode)list.children().getFirst(),operands,SourceProvenance.of(index,list),list);
    }

    @Test void repeatedPropertyOccurrencesPreserveOrder() {
        var f = form("<OBJECT SENSOR (SIZE 1) (FLAG) (SIZE 2)>");
        var c = candidate(DeclarationKind.OBJECT,f,0);
        var props = new ArrayList<PropertyOccurrence>();
        for (int i=2;i<f.children().size();i++) {
            var l=(ListNode)f.children().get(i);
            var operands = l.children().size()==1 ? List.<SemanticExpression>of()
                    : List.<SemanticExpression>of(new LiteralExpression(provenance(l.children().get(1)),(AtomNode)l.children().get(1)));
            props.add(property(l,0,operands));
        }
        var symbols = new ArrayList<>(List.of(symbol(c,1,SymbolEligibility.ORDINARY)));
        var d = new Declaration(c,symbols,props);
        props.clear(); symbols.clear();
        assertEquals(List.of("SIZE","FLAG","SIZE"),d.properties().stream().map(o -> o.name().value()).toList());
        assertEquals(1,d.symbols().size());
        assertThrows(UnsupportedOperationException.class, () -> d.symbols().clear());
        assertThrows(UnsupportedOperationException.class, () -> d.properties().clear());
        assertTrue(d.properties().get(1).expressions().isEmpty());
        var last = (LiteralExpression)d.properties().getLast().expressions().getFirst();
        assertEquals("2",last.sourceNode().token().lexeme());
        assertThrows(IllegalArgumentException.class, () -> new Declaration(c,d.symbols(),d.properties().reversed()));
        assertThrows(IllegalArgumentException.class, () -> new Declaration(c,d.symbols(),List.of(d.properties().getFirst(),d.properties().getFirst())));
    }

    @ParameterizedTest @EnumSource(value=DeclarationKind.class, names={"ROOM","OBJECT"}, mode=EnumSource.Mode.EXCLUDE)
    void onlyEntityDeclarationsCarryProperties(DeclarationKind kind) {
        var f = form("<ANY A (SIZE)>");
        var c = candidate(kind,f,0);
        var prop = property((ListNode)f.children().get(2),0,List.of());
        assertThrows(IllegalArgumentException.class, () -> new Declaration(c,List.of(symbol(c,1,SymbolEligibility.ORDINARY)),List.of(prop)));
    }

    @Test void declarationNullContracts() {
        var d = declaration(DeclarationKind.ROOM,"<ROOM A>");
        assertThrows(NullPointerException.class, () -> new Declaration(null,d.symbols(),List.of()));
        assertThrows(NullPointerException.class, () -> new Declaration(d.candidate(),null,List.of()));
        assertThrows(NullPointerException.class, () -> new Declaration(d.candidate(),d.symbols(),null));
        assertThrows(NullPointerException.class, () -> new Declaration(d.candidate(),Arrays.asList((DeclaredSymbol)null),List.of()));
        assertThrows(NullPointerException.class, () -> new Declaration(d.candidate(),d.symbols(),Arrays.asList((PropertyOccurrence)null)));
    }

    @Test void propertiesMustIdentifyOriginalDirectChildren() {
        var d = declaration(DeclarationKind.ROOM, "<ROOM A (SIZE 1)>");
        var wrong = property(list("(SIZE 1)"),0,List.of());
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),d.symbols(),List.of(wrong)));
        var original = (ListNode)d.sourceNode().children().get(2);
        var wrongIndex = property(original,1,List.of());
        assertThrows(IllegalArgumentException.class, () -> new Declaration(d.candidate(),d.symbols(),List.of(wrongIndex)));
    }
}
