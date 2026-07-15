package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

final class PluginDescriptorReader {
    private static final String PATH = "META-INF/modular-search/plugin.properties";

    PluginDescriptor read(Path jarPath) {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            JarEntry entry = jar.getJarEntry(PATH);
            if (entry == null) throw new PluginManagementException("Plugin descriptor is missing in " + jarPath);
            Properties p = new Properties();
            try (InputStream in = jar.getInputStream(entry)) { p.load(in); }
            return new PluginDescriptor(required(p,"plugin.id",jarPath),
                    required(p,"plugin.version",jarPath),
                    required(p,"plugin.class",jarPath),
                    jarPath.toAbsolutePath().normalize(),
                    Arrays.stream(p.getProperty("plugin.requires","").split(","))
                            .map(String::trim).filter(s -> !s.isEmpty()).distinct().toList());
        } catch (IOException e) {
            throw new PluginManagementException("Failed to read plugin descriptor: " + jarPath, e);
        }
    }

    private String required(Properties p, String key, Path jar) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank())
            throw new PluginManagementException("Required property " + key + " is missing in " + jar);
        return value.trim();
    }
}
