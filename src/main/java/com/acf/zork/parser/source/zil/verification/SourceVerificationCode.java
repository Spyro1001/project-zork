package com.acf.zork.parser.source.zil.verification;

/** Stable classifications for external-source verification failures. */
public enum SourceVerificationCode {
    SOURCE_ROOT_NOT_FOUND(true),
    SOURCE_ROOT_NOT_DIRECTORY(true),
    SOURCE_ROOT_UNREADABLE(true),
    SOURCE_ROOT_SYMBOLIC_LINK(true),
    SOURCE_INVENTORY_SIZE_LIMIT(true),
    SOURCE_FILE_NOT_FOUND(false),
    SOURCE_PATH_CASE_MISMATCH(false),
    SOURCE_PATH_UNREPRESENTABLE(false),
    SOURCE_PATH_ESCAPE(false),
    SOURCE_SYMBOLIC_LINK(false),
    SOURCE_PARENT_NOT_DIRECTORY(false),
    SOURCE_NOT_REGULAR_FILE(false),
    SOURCE_FILE_UNREADABLE(false),
    SOURCE_READ_FAILURE(false),
    SOURCE_FILE_SIZE_LIMIT(false),
    SOURCE_LENGTH_MISMATCH(false),
    SOURCE_DIGEST_MISMATCH(false),
    SOURCE_UNEXPECTED_BOM(false),
    SOURCE_DECODING_FAILURE(false);

    private final boolean rootScoped;

    SourceVerificationCode(boolean rootScoped) {
        this.rootScoped = rootScoped;
    }

    /** True for failures that prevent verification of the inventory as a whole. */
    public boolean rootScoped() {
        return rootScoped;
    }
}
