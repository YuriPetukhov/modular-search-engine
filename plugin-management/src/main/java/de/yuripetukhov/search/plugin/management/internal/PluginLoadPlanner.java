package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import java.util.*;

final class PluginLoadPlanner {
    List<PluginDescriptor> plan(Collection<PluginDescriptor> descriptors) {
        Map<String,PluginDescriptor> byId = new HashMap<>();
        for (PluginDescriptor d : descriptors) {
            if (byId.putIfAbsent(d.id(), d) != null)
                throw new PluginManagementException("Duplicate plugin ID: " + d.id());
        }
        Map<String,Integer> remaining = new HashMap<>();
        Map<String,List<String>> dependents = new HashMap<>();
        for (PluginDescriptor d : descriptors) {
            remaining.put(d.id(), d.requiredPluginIds().size());
            for (String required : d.requiredPluginIds()) {
                if (!byId.containsKey(required))
                    throw new PluginManagementException("Plugin " + d.id() + " requires missing plugin " + required);
                dependents.computeIfAbsent(required, ignored -> new ArrayList<>()).add(d.id());
            }
        }
        PriorityQueue<String> ready = new PriorityQueue<>();
        remaining.forEach((id,count) -> { if (count == 0) ready.add(id); });
        List<PluginDescriptor> result = new ArrayList<>();
        while (!ready.isEmpty()) {
            String id = ready.remove(); result.add(byId.get(id));
            for (String dep : dependents.getOrDefault(id,List.of())) {
                int count = remaining.compute(dep,(k,v) -> v-1);
                if (count == 0) ready.add(dep);
            }
        }
        if (result.size() != descriptors.size())
            throw new PluginManagementException("Circular plugin dependency detected");
        return List.copyOf(result);
    }
}
