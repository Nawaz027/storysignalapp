package com.storysignal.generation.dto;

/**
 * A content pillar for reel generation. Starting set, not a locked taxonomy — add more as the
 * channel's content mix grows.
 */
public enum ReelFormat {
    /** Neutral explainer: what happened and why it matters. Today's default behavior. */
    NEWS_EXPLAINER,
    /** Explicit personal opinion/POV on the story, not just a neutral recap. */
    HOT_TAKE,
    /** Terse, ~15s treatment built to sit inside a multi-story roundup reel. */
    QUICK_RECAP
}
