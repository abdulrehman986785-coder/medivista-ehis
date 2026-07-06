package com.medivista.ehis.plugin;

import java.nio.file.Path;

/** Runtime context passed to plugins during {@link EhisPlugin#onLoad}. */
public record PluginContext(Path pluginDirectory) {

}
