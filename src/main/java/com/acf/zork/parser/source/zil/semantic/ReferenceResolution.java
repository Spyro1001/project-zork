package com.acf.zork.parser.source.zil.semantic;

/** Four disjoint outcomes of the supported static reference profile. */
public sealed interface ReferenceResolution
        permits ResolvedReference, UnresolvedReference, AmbiguousReference, ReviewRequiredReference {}
