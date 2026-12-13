package com.bookstore.profiler;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RepositoryProfiler {

    Logger logger = LoggerFactory.getLogger(this.getClass());

    @Pointcut("execution(public * org.springframework.data.repository.Repository+.*(..))")
    public void intercept() {
    }

    @Around("intercept()")
    public Object profile(ProceedingJoinPoint joinPoint) throws Throwable {

        long startMs = System.currentTimeMillis();

        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            logger.error(e.getMessage(), e);
            throw e;
        } finally {
            long elapsedMs = System.currentTimeMillis() - startMs;

            // you may like to use logger.debug
            logger.info(joinPoint.getTarget() + "." + joinPoint.getSignature()
                    + ": Execution time: " + elapsedMs + " ms");
        }
    }
}
