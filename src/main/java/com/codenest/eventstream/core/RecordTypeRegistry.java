package com.codenest.eventstream.core;

import com.codenest.eventstream.types.access.AccessRecordModule;
import com.codenest.eventstream.types.device.DeviceEventModule;
import com.codenest.eventstream.types.sensor.SensorReadingModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The one place that lists the record types, in classification order.
 *
 * <p>Adding a type means one more {@code register} call below. Tests build their own
 * registries from a subset.
 */
public final class RecordTypeRegistry {

    private final List<RecordTypeModule> modules = new ArrayList<>();

    public static RecordTypeRegistry withDefaults() {
        return new RecordTypeRegistry()
                .register(new SensorReadingModule())
                .register(new DeviceEventModule())
                .register(new AccessRecordModule());
    }

    public RecordTypeRegistry register(RecordTypeModule module) {
        modules.add(Objects.requireNonNull(module, "module"));
        return this;
    }

    public List<RecordTypeModule> modules() {
        return Collections.unmodifiableList(modules);
    }
}
