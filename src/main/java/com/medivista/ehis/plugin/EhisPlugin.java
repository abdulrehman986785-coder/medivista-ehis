package com.medivista.ehis.plugin;

/**
 * Contract implemented by optional EHIS extension plugins (billing connectors, regional codesets).
 */
public interface EhisPlugin {

    String id();

    String name();

    String version();

    void onLoad(PluginContext context);

    void onUnload();
}
