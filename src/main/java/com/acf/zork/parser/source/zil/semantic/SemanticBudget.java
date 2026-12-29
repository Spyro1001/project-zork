package com.acf.zork.parser.source.zil.semantic;

/** Invocation-local aggregate accounting; independent of pass-local allowances. */
final class SemanticBudget {
    private long traversalRemaining;
    private int diagnosticsRemaining;

    SemanticBudget(long traversalUnits, int diagnostics) {
        traversalRemaining = traversalUnits;
        diagnosticsRemaining = diagnostics;
    }

    /** Component-level calls retain their existing independent budget contract. */
    static SemanticBudget standalone() {
        return new SemanticBudget(Long.MAX_VALUE, Integer.MAX_VALUE);
    }

    boolean chargeTraversal(long units) {
        if (units > traversalRemaining) return false;
        traversalRemaining -= units;
        return true;
    }

    boolean chargeDiagnostic() {
        if (diagnosticsRemaining == 0) return false;
        diagnosticsRemaining--;
        return true;
    }
}
