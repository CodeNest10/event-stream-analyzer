package com.codenest.eventstream.types.sensor;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.core.RecordTypeModule;

/** Factory/descriptor for the sensor-reading record type. */
public final class SensorReadingModule implements RecordTypeModule {

    @Override
    public String typeName() {
        return "sensor-reading";
    }

    @Override
    public String outputName() {
        return "sensors";
    }

    @Override
    public Aggregator newAggregator() {
        return new SensorReadingAggregator();
    }
}
