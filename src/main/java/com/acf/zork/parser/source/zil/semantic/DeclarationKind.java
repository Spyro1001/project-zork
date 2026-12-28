package com.acf.zork.parser.source.zil.semantic;

/** Source declaration categories, not runtime types or compiler namespaces. */
public enum DeclarationKind {
    ROOM(SymbolDomain.ENTITY),
    OBJECT(SymbolDomain.ENTITY),
    ROUTINE(SymbolDomain.ROUTINE),
    GLOBAL(SymbolDomain.VARIABLE),
    CONSTANT(SymbolDomain.CONSTANT),
    DIRECTIONS(SymbolDomain.DIRECTION),
    PROPDEF(SymbolDomain.PROPERTY_DEFAULT);

    private final SymbolDomain domain;

    DeclarationKind(SymbolDomain domain) {
        this.domain = domain;
    }

    public SymbolDomain domain() {
        return domain;
    }
}
