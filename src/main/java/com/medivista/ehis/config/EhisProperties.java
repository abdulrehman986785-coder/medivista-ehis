package com.medivista.ehis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Central EHIS configuration bound from application.yml / environment variables.
 */
@ConfigurationProperties(prefix = "ehis")
public class EhisProperties {

    private ThreadPool threadPool = new ThreadPool();
    private OAuth oauth = new OAuth();
    private Storage storage = new Storage();
    private Plugins plugins = new Plugins();

    public ThreadPool getThreadPool() {
        return threadPool;
    }

    public void setThreadPool(ThreadPool threadPool) {
        this.threadPool = threadPool;
    }

    public OAuth getOauth() {
        return oauth;
    }

    public void setOauth(OAuth oauth) {
        this.oauth = oauth;
    }

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public Plugins getPlugins() {
        return plugins;
    }

    public void setPlugins(Plugins plugins) {
        this.plugins = plugins;
    }

    public static class ThreadPool {
        private int coreSize = 4;
        private int maxSize = 16;
        private int queueCapacity = 200;

        public int getCoreSize() { return coreSize; }
        public void setCoreSize(int coreSize) { this.coreSize = coreSize; }
        public int getMaxSize() { return maxSize; }
        public void setMaxSize(int maxSize) { this.maxSize = maxSize; }
        public int getQueueCapacity() { return queueCapacity; }
        public void setQueueCapacity(int queueCapacity) { this.queueCapacity = queueCapacity; }
    }

    public static class OAuth {
        private boolean googleEnabled;
        private boolean linkedinEnabled;
        private boolean twitterEnabled;
        private boolean instagramEnabled;

        public boolean isGoogleEnabled() { return googleEnabled; }
        public void setGoogleEnabled(boolean googleEnabled) { this.googleEnabled = googleEnabled; }
        public boolean isLinkedinEnabled() { return linkedinEnabled; }
        public void setLinkedinEnabled(boolean linkedinEnabled) { this.linkedinEnabled = linkedinEnabled; }
        public boolean isTwitterEnabled() { return twitterEnabled; }
        public void setTwitterEnabled(boolean twitterEnabled) { this.twitterEnabled = twitterEnabled; }
        public boolean isInstagramEnabled() { return instagramEnabled; }
        public void setInstagramEnabled(boolean instagramEnabled) { this.instagramEnabled = instagramEnabled; }
    }

    public static class Storage {
        private String root = "./data";

        public String getRoot() { return root; }
        public void setRoot(String root) { this.root = root; }
    }

    public static class Plugins {
        private String directory = "./plugins";

        public String getDirectory() { return directory; }
        public void setDirectory(String directory) { this.directory = directory; }
    }

}
