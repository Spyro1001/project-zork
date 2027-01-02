package com.acf.zork.parser.source.zil.export;

import static com.acf.zork.parser.source.zil.export.ArtifactValues.require;

/** Supplied independently observed counts. Model validation reconciles them,
 * whereas a later producer establishes whether they actually match its input. */
public record GraphPopulation(long documents, long declarations, long symbols, long references, long includes) {
    public GraphPopulation {
        require(documents > 0 && declarations >= 0 && symbols >= 0 && references >= 0 && includes >= 0,
                "Invalid graph population");
        try {
            Math.addExact(Math.addExact(documents,declarations), Math.addExact(symbols,references));
            Math.addExact(Math.addExact(includes,declarations),Math.addExact(symbols,Math.multiplyExact(2L,references)));
        } catch (ArithmeticException e) { throw new IllegalArgumentException("Graph population overflow",e); }
    }
    public long nodeCount() { return documents + declarations + symbols + references; }
    public long relationshipCount() { return includes + declarations + symbols + 2L * references; }
}
