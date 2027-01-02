package com.mycompany.myapp.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.aop.interceptor.SimpleAsyncUncaughtExceptionHandler;
import org.springframework.boot.autoconfigure.task.TaskExecutionProperties;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;
import tech.jhipster.async.ExceptionHandlingAsyncTaskExecutor;

/**
 * Unit tests for the {@link AsyncConfiguration} class.
 */
class AsyncConfigurationTest {

    private final TaskExecutionProperties properties = new TaskExecutionProperties();

    @Test
    void runsTheTasksInAThreadOfTheConfiguration() throws Exception {
        properties.setThreadNamePrefix("async-test-");
        properties.getPool().setCoreSize(1);
        properties.getPool().setMaxSize(2);
        properties.getPool().setQueueCapacity(3);
        var executor = (ExceptionHandlingAsyncTaskExecutor) new AsyncConfiguration(properties).getAsyncExecutor();
        executor.afterPropertiesSet();

        try {
            var pool = (ThreadPoolTaskExecutor) ReflectionTestUtils.getField(executor, "executor");
            assertThat(pool.getCorePoolSize()).isEqualTo(1);
            assertThat(pool.getMaxPoolSize()).isEqualTo(2);
            assertThat(pool.getQueueCapacity()).isEqualTo(3);
            assertThat(executor.submit(() -> Thread.currentThread().getName()).get()).startsWith("async-test-");
        } finally {
            executor.destroy();
        }
    }

    @Test
    void logsTheExceptionsOfTheTasks() {
        assertThat(new AsyncConfiguration(properties).getAsyncUncaughtExceptionHandler()).isInstanceOf(
            SimpleAsyncUncaughtExceptionHandler.class
        );
    }
}
