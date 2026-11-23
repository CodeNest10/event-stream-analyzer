package com.codenest.eventstream.core;

/**
 * What the application needs to know about one record type: its name, its output file,
 * and how to build an aggregator for it.
 *
 * <p>Each module is the factory for its own aggregator, which keeps that knowledge with
 * the type instead of in the engine.
 */
public interface RecordTypeModule {

    /** Human-readable type name, e.g. {@code "sensor-reading"}. */
    String typeName();

    /** Output file base name without extension, e.g. {@code "sensors"}. */
    String outputName();

    /** A new, empty aggregator for this record type. */
    Aggregator newAggregator();
}
