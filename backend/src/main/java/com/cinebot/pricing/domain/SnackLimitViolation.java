package com.cinebot.pricing.domain;

/** Pure snack-basket failures (BR-19a). Inactive snacks need the catalogue and are not decided here. */
public enum SnackLimitViolation {
    TOO_MANY_LINES,
    QUANTITY_OUT_OF_RANGE
}
