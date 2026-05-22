package com.example.logtracing.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @Traced annotation marks methods that should be automatically logged
 * with entry/exit points, execution time, and correlation ID via AOP.
 *
 * Usage:
 *   @Traced
 *   public void businessLogic() { ... }
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Traced {

    /**
     * Optional name to identify the traced method in logs.
     * If not provided, defaults to the class + method name.
     */
    String value() default "";

    /**
     * Optional description of what the method does.
     */
    String description() default "";
}

