package org.mesdag.portlib.event;

import org.mesdag.portlib.wrapper.PortEnvironment;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PortEventBusSubscriber {
    PortEnvironment[] value() default {PortEnvironment.CLIENT, PortEnvironment.DEDICATED_SERVER};
}
