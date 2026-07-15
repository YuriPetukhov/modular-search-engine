package de.yuripetukhov.search.plugin.management.api;

public final class PluginManagementException extends RuntimeException {
    public PluginManagementException(String message) { super(message); }
    public PluginManagementException(String message, Throwable cause) { super(message, cause); }
}
