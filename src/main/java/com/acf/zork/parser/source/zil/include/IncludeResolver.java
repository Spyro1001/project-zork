package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.Parser;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;

import java.util.Objects;
import java.util.function.Function;

/** Stateless static dependency resolver over a complete verified snapshot. */
public final class IncludeResolver {
    public IncludeResolutionResult resolve(VerifiedSource source, ToolIdentity toolIdentity) {
        return resolve(source, toolIdentity, IncludeResolutionLimits.DEFAULT);
    }

    public IncludeResolutionResult resolve(VerifiedSource source, ToolIdentity toolIdentity,
                                           IncludeResolutionLimits limits) {
        return resolve(source, toolIdentity, limits,
                file -> new Parser().parse(new Lexer().lex(file.path(), file.text())));
    }

    /** Package-private test seam; production always uses the genuine lexer and parser. */
    IncludeResolutionResult resolve(VerifiedSource source, ToolIdentity toolIdentity,
                                    IncludeResolutionLimits limits,
                                    Function<VerifiedSourceFile, ParseResult> parseDocument) {
        return new IncludeResolutionSession(Objects.requireNonNull(source, "source"),
                Objects.requireNonNull(toolIdentity, "toolIdentity"), Objects.requireNonNull(limits, "limits"),
                Objects.requireNonNull(parseDocument, "parseDocument")).run();
    }
}
