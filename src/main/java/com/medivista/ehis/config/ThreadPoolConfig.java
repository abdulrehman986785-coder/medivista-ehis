package com.medivista.ehis.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Thread pool used by async clinical workflows, notification dispatch, and import jobs.
 */
@Configuration
@EnableConfigurationProperties(EhisProperties.class)
public class ThreadPoolConfig {

    @Bean(name = "ehisTaskExecutor")
    public Executor ehisTaskExecutor(EhisProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        EhisProperties.ThreadPool tp = properties.getThreadPool();
        executor.setCorePoolSize(tp.getCoreSize());
        executor.setMaxPoolSize(tp.getMaxSize());
        executor.setQueueCapacity(tp.getQueueCapacity());
        executor.setThreadNamePrefix("ehis-worker-");
        executor.initialize();
        return executor;
    }

}
