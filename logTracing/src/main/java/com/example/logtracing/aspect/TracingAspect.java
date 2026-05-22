package com.example.logtracing.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * TracingAspect provides automatic entry/exit logging via AOP for methods
 * annotated with @Traced.
 *
 * Features:
 *  - Logs method entry with arguments
 *  - Logs method exit with return value (if present)
 *  - Measures execution time
 *  - Auto-includes correlationId from MDC on every log line
 *  - Logs exceptions with stack trace
 *  - Works cross-service when RestTemplate interceptor propagates the ID
 */
@Aspect
@Component
public class TracingAspect {

    private static final Logger log = LoggerFactory.getLogger(TracingAspect.class);

    /**
     * Pointcut + advice that intercepts all methods annotated with @Traced.
     * Wraps execution with entry, exit, timing, and exception handling logs.
     */
    @Around("@annotation(com.example.logtracing.aspect.Traced)")
    public Object traceMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {

        MethodSignature signature  = (MethodSignature) joinPoint.getSignature();
        Method method              = signature.getMethod();
        Traced annotation           = method.getAnnotation(Traced.class);

        // Build method identifier for logs
        String methodName = annotation.value().isBlank()
                ? signature.getDeclaringTypeName() + "." + signature.getName()
                : annotation.value();

        String description = annotation.description().isBlank()
                ? ""
                : " -- " + annotation.description();

        // Log entry with arguments
        Object[] args = joinPoint.getArgs();
        String argsStr = args.length > 0 ? Arrays.toString(args) : "none";
        log.info("TRACE_ENTRY: method={}, args={}{}", methodName, argsStr, description);

        long startTime = System.currentTimeMillis();

        try {
            // Execute the actual method
            Object result = joinPoint.proceed();

            // Log successful exit with return value
            long duration = System.currentTimeMillis() - startTime;
            String resultStr = result != null ? result.toString() : "void";
            log.info("TRACE_EXIT: method={}, result={}, durationMs={}",
                    methodName, resultStr, duration);

            return result;

        } catch (Throwable throwable) {
            // Log exception with stack trace
            long duration = System.currentTimeMillis() - startTime;
            log.error("TRACE_EXCEPTION: method={}, exception={}, durationMs={}",
                    methodName, throwable.getMessage(), duration, throwable);

            // Re-throw so Spring/caller handles it normally
            throw throwable;
        }
    }
}


