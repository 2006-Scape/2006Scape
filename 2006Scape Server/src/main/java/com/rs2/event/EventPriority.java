package com.rs2.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares execution priority for an {@link EventSubscriber}.
 * Higher priorities execute earlier in the subscriber chain.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EventPriority {

    Level value() default Level.NORMAL;

    enum Level {
        LOWEST(-2),
        LOW(-1),
        NORMAL(0),
        HIGH(1),
        HIGHEST(2);

        private final int weight;

        Level(int weight) {
            this.weight = weight;
        }

        public int getWeight() {
            return weight;
        }
    }
}
