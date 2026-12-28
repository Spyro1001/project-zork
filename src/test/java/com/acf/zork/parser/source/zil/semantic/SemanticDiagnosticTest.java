package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeDiagnosticCode;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.EnumSet;
import java.util.ArrayList;
import java.util.List;

import static com.acf.zork.parser.source.zil.semantic.SemanticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SemanticDiagnosticTest {
    @ParameterizedTest @EnumSource(SemanticDiagnosticCode.class)
    void codesRetainLocationAndStableSeverity(SemanticDiagnosticCode code) {
        var location=span("test.zil",0,1);
        var diagnostic=new SemanticDiagnostic(code,"synthetic finding",location);
        SourceDiagnostic view=diagnostic;
        var fatal=EnumSet.of(SemanticDiagnosticCode.INVALID_DECLARATION,SemanticDiagnosticCode.INVALID_PROPERTY_DECLARATION,
                SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED);
        assertEquals(fatal.contains(code) ? DiagnosticSeverity.ERROR : DiagnosticSeverity.WARNING,view.severity());
        assertSame(location,view.span());
        assertEquals("synthetic finding",view.message());
        assertSame(code,diagnostic.code());
        var other=new SemanticDiagnostic(code,"synthetic finding",span("test.zil",0,1));
        assertEquals(other,diagnostic);
        assertEquals(other.hashCode(),diagnostic.hashCode());
        assertNotEquals(diagnostic,new SemanticDiagnostic(code,"other",location));
    }

    @ParameterizedTest @ValueSource(strings={""," ","\n","\t"})
    void blankMessageRejected(String text) {
        assertThrows(IllegalArgumentException.class, () -> new SemanticDiagnostic(SemanticDiagnosticCode.INVALID_DECLARATION,text,span("test.zil",0,1)));
    }

    @Test void nullFieldsRejected() {
        var code=SemanticDiagnosticCode.INVALID_DECLARATION;
        var span=span("test.zil",0,1);
        assertThrows(NullPointerException.class, () -> new SemanticDiagnostic(null,"message",span));
        assertThrows(NullPointerException.class, () -> new SemanticDiagnostic(code,null,span));
        assertThrows(NullPointerException.class, () -> new SemanticDiagnostic(code,"message",null));
    }

    @Test void zeroWidthDiagnosticLocationSupported() {
        var span=span("test.zil",0,0);
        assertEquals(span,new SemanticDiagnostic(SemanticDiagnosticCode.SEMANTIC_RESOURCE_LIMIT_EXCEEDED,"limit",span).span());
    }
    @Test void stagePrecedenceAndStableTieOrderingPreserveOriginalFindings() {
        var span=span("a.zil",1,2);
        var lexical = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER,"lexical",span);
        var syntax = new SyntaxDiagnostic(SyntaxDiagnosticCode.UNSUPPORTED_SYNTAX,"syntax",span);
        var include = new IncludeDiagnostic(IncludeDiagnosticCode.INVALID_INCLUDE_DIRECTIVE,"include",span);
        var semantic = new SemanticDiagnostic(SemanticDiagnosticCode.INVALID_DECLARATION,"semantic",span);
        var tie = new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_IDENTIFIER,"tie",span);
        List<SourceDiagnostic> supplied=new ArrayList<>(List.of(semantic,include,tie,syntax,lexical));
        var ordered=SemanticDiagnostics.orderedAll(supplied);
        supplied.clear();
        assertEquals(List.of(lexical,syntax,include,semantic,tie),ordered);
        assertSame(lexical,ordered.get(0));
        assertSame(syntax,ordered.get(1));
        assertSame(include,ordered.get(2));
        assertSame(semantic,ordered.get(3));
        assertSame(tie,ordered.get(4));
        assertThrows(UnsupportedOperationException.class,ordered::clear);
    }

    @Test void pathStartAndEndPrecedeStage() {
        var first = new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_REFERENCE,"first",span("A.zil",0,1));
        var second = new SemanticDiagnostic(SemanticDiagnosticCode.UNSUPPORTED_REFERENCE,"second",span("a.zil",0,1));
        var third = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER,"third",span("a.zil",0,2));
        var fourth = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER,"fourth",span("a.zil",1,2));
        assertEquals(List.of(first,second,third,fourth),SemanticDiagnostics.orderedAll(List.of(fourth,third,second,first)));
    }
}
