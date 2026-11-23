package com.codenest.eventstream.core;

import com.codenest.eventstream.input.ParsedRecord;
import java.util.Map;

/**
 * A link in the classification chain, and the accumulator for the record type it owns.
 *
 * <p>Chain of Responsibility: the engine offers each record to the links in turn and the
 * first one to recognise it consumes it, so there is no central switch on record type.
 */
public interface Aggregator {

    /** @return {@code true} if this aggregator recognised and consumed the record */
    boolean accept(ParsedRecord record);

    /** The aggregated result, ready to be handed to a writer. Empty map when nothing matched. */
    Map<String, Object> result();
}
