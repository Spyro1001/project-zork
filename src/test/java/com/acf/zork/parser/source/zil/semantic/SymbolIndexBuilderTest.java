package com.acf.zork.parser.source.zil.semantic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;

class SymbolIndexBuilderTest {
    @ParameterizedTest @EnumSource(DeclarationKind.class)
    void domainAndOriginalOccurrence(DeclarationKind kind) {
        String tail = switch (kind) {
            case ROUTINE -> " ()";
            case GLOBAL, CONSTANT, PROPDEF -> " 1";
            default -> "";
        };
        var declaration = declaration(kind, "<" + kind + " X" + tail + ">");
        var builder = new SymbolIndexBuilder();
        builder.add(declaration);
        var index = builder.freeze();
        var symbol = declaration.symbols().getFirst();
        assertSame(symbol,index.lookup(key(kind.domain(),"X")).getFirst());
        assertTrue(builder.duplicates().toList().isEmpty());
    }

    @Test void duplicatesAcrossDomainsAndDirectionMembers() {
        var doc = document(PATH,"<ROOM X><GLOBAL X 1><OBJECT X><DIRECTIONS X X Y><CONSTANT X 1><OBJECT x>");
        var kinds = List.of(DeclarationKind.ROOM,DeclarationKind.GLOBAL,DeclarationKind.OBJECT,
                DeclarationKind.DIRECTIONS,DeclarationKind.CONSTANT,DeclarationKind.OBJECT);
        var builder = new SymbolIndexBuilder();
        var accepted = new java.util.ArrayList<Declaration>();
        for (int i=0;i<kinds.size();i++) {
            var declaration = declaration(kinds.get(i),(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(i),i);
            accepted.add(declaration);
            builder.add(declaration);
        }
        var index = builder.freeze();
        assertEquals(List.of(key(SymbolDomain.ENTITY,"X"),key(SymbolDomain.VARIABLE,"X"),
                        key(SymbolDomain.DIRECTION,"X"),key(SymbolDomain.DIRECTION,"Y"),key(SymbolDomain.CONSTANT,"X"),
                        key(SymbolDomain.ENTITY,"x")),List.copyOf(index.entries().keySet()));
        assertEquals(List.of(accepted.get(0).symbols().getFirst(),accepted.get(2).symbols().getFirst()),
                index.lookup(key(SymbolDomain.ENTITY,"X")));
        assertEquals(accepted.get(3).symbols().subList(0,2),index.lookup(key(SymbolDomain.DIRECTION,"X")));
        assertEquals(List.of(accepted.get(2).symbols().getFirst(),accepted.get(3).symbols().get(1)),
                builder.duplicates().toList());
        assertEquals(8,index.entries().values().stream().mapToInt(g -> g.occurrences().size()).sum());
    }

    @Test void snapshotsImmutableAndIndependentFromLaterAdds() {
        var doc = document(PATH,"<ROOM X><OBJECT X>");
        var builder = new SymbolIndexBuilder();
        var a = declaration(DeclarationKind.ROOM,(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(0),0);
        var b = declaration(DeclarationKind.OBJECT,(com.acf.zork.parser.source.zil.syntax.FormNode)doc.expressions().get(1),1);
        builder.add(a);
        var first = builder.freeze();
        builder.add(b);
        var second = builder.freeze();
        assertEquals(1,first.lookup(key(SymbolDomain.ENTITY,"X")).size());
        assertEquals(2,second.lookup(key(SymbolDomain.ENTITY,"X")).size());
        assertThrows(UnsupportedOperationException.class,first.entries()::clear);
        assertThrows(UnsupportedOperationException.class,second.lookup(key(SymbolDomain.ENTITY,"X"))::clear);
        assertThrows(UnsupportedOperationException.class,second.lookup(key(SymbolDomain.ROUTINE,"MISSING"))::clear);
    }

    @Test void excludedSymbolsNeverCreateKeyOrDuplicate() {
        var c = candidate(DeclarationKind.ROOM,form("<ROOM A!-B>"),0);
        var builder = new SymbolIndexBuilder();
        builder.add(new Declaration(c,List.of(symbol(c,1,SymbolEligibility.REVIEW_REQUIRED)),List.of()));
        assertTrue(builder.freeze().entries().isEmpty());
        assertTrue(builder.duplicates().toList().isEmpty());
    }
}
