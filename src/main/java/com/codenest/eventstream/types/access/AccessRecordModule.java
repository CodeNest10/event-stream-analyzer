package com.codenest.eventstream.types.access;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.core.RecordTypeModule;

/** Factory/descriptor for the access-record record type. */
public final class AccessRecordModule implements RecordTypeModule {

    @Override
    public String typeName() {
        return "access-record";
    }

    @Override
    public String outputName() {
        return "access";
    }

    @Override
    public Aggregator newAggregator() {
        return new AccessRecordAggregator();
    }
}
