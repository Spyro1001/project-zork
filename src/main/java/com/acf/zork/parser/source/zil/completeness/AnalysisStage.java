package com.acf.zork.parser.source.zil.completeness;

/** Evidence origin; diagnostic precedence remains lexical, syntax, include, semantic. */
public enum AnalysisStage {
    SOURCE_IDENTITY, LEXICAL, STRUCTURAL, DEPENDENCY, STATIC_SEMANTIC, COMPLETENESS
}
