package com.medivista.ehis.plugin;

import com.medivista.ehis.config.EhisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/**
 * Discovers and loads EHIS plugins from the configured directory via ServiceLoader.
 */
@Component
public class PluginManager {

    private static final Logger log = LoggerFactory.getLogger(PluginManager.class);

    private final EhisProperties properties;
    private final List<EhisPlugin> loaded = new ArrayList<>();

    public PluginManager(EhisProperties properties) {
        this.properties = properties;
    }

    public void loadAll() {
        Path dir = Path.of(properties.getPlugins().getDirectory());
        if (!Files.isDirectory(dir)) {
            log.info("Plugin directory not present: {}", dir);
            return;
        }
        ServiceLoader<EhisPlugin> loader = ServiceLoader.load(EhisPlugin.class);
        for (EhisPlugin plugin : loader) {
            plugin.onLoad(new PluginContext(dir));
            loaded.add(plugin);
            log.info("Loaded plugin {} v{}", plugin.name(), plugin.version());
        }
    }

    public List<EhisPlugin> loadedPlugins() {
        return List.copyOf(loaded);
    }

}
