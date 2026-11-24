package com.codenest.eventstream.types.device;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.core.RecordTypeModule;

/** Factory/descriptor for the device-event record type. */
public final class DeviceEventModule implements RecordTypeModule {

    @Override
    public String typeName() {
        return "device-event";
    }

    @Override
    public String outputName() {
        return "devices";
    }

    @Override
    public Aggregator newAggregator() {
        return new DeviceEventAggregator();
    }
}
