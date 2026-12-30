package com.acf.zork.parser.source.zil.completeness;

/** Recognition-stage termination only, distinct from later assessment execution
 * and language coverage status. An ordinary completed recognition may have gaps. */
public enum RecognitionStatus {
    COMPLETE,
    MISSING_EVIDENCE,
    TRAVERSAL_LIMIT_EXCEEDED,
    OUTCOME_LIMIT_EXCEEDED,
    DIAGNOSTIC_LINK_LIMIT_EXCEEDED
}
