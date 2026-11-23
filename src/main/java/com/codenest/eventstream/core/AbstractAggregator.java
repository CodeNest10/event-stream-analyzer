package com.codenest.eventstream.core;

import com.codenest.eventstream.input.ParsedRecord;

/**
 * Template Method for the recognise-then-consume step.
 *
 * <p>{@link #accept} is final so no subclass can consume a record it has not recognised,
 * or claim one without accumulating it - either would quietly break the chain.
 */
public abstract class AbstractAggregator implements Aggregator {

    @Override
    public final boolean accept(ParsedRecord record) {
        if (record == null || !matches(record)) {
            return false;
        }
        consume(record);
        return true;
    }

    /** Required keys present and valid for this record type? */
    protected abstract boolean matches(ParsedRecord record);

    /** Fold an already-approved record into the accumulators. */
    protected abstract void consume(ParsedRecord record);
}
