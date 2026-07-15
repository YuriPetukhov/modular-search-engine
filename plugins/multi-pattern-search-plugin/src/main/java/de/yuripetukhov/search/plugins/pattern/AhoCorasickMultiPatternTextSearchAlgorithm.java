package de.yuripetukhov.search.plugins.pattern;

import de.yuripetukhov.search.spi.pattern.MultiPatternTextSearchAlgorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

final class AhoCorasickMultiPatternTextSearchAlgorithm
        implements MultiPatternTextSearchAlgorithm {

    @Override
    public Map<String, List<Integer>> findAll(
            String text,
            List<String> patterns,
            boolean caseSensitive
    ) {
        Objects.requireNonNull(text, "Text must not be null");
        Objects.requireNonNull(patterns, "Patterns must not be null");

        Map<String, List<Integer>> result = new LinkedHashMap<>();
        Node root = buildAutomaton(patterns, caseSensitive, result);

        if (result.isEmpty()) {
            return result;
        }

        Node current = root;

        for (int index = 0; index < text.length(); index++) {
            char symbol = normalize(text.charAt(index), caseSensitive);

            while (current != root && !current.children.containsKey(symbol)) {
                current = current.failure;
            }

            Node next = current.children.get(symbol);
            current = next == null ? root : next;

            for (OutputPattern output : current.outputs) {
                int start = index - output.length() + 1;
                if (start >= 0) {
                    result.get(output.pattern()).add(start);
                }
            }
        }

        return result;
    }

    private Node buildAutomaton(
            List<String> patterns,
            boolean caseSensitive,
            Map<String, List<Integer>> result
    ) {
        Node root = new Node();
        root.failure = root;

        for (String rawPattern : patterns) {
            if (rawPattern == null || rawPattern.isBlank()) {
                continue;
            }

            String pattern = rawPattern.trim();
            if (result.containsKey(pattern)) {
                continue;
            }

            result.put(pattern, new ArrayList<>());
            Node current = root;

            for (int index = 0; index < pattern.length(); index++) {
                char symbol = normalize(pattern.charAt(index), caseSensitive);
                current = current.children.computeIfAbsent(
                        symbol,
                        ignored -> new Node()
                );
            }

            current.outputs.add(new OutputPattern(pattern, pattern.length()));
        }

        Queue<Node> queue = new ArrayDeque<>();

        for (Node child : root.children.values()) {
            child.failure = root;
            queue.add(child);
        }

        while (!queue.isEmpty()) {
            Node node = queue.remove();

            for (Map.Entry<Character, Node> transition
                    : node.children.entrySet()) {
                char symbol = transition.getKey();
                Node child = transition.getValue();
                Node failure = node.failure;

                while (failure != root
                        && !failure.children.containsKey(symbol)) {
                    failure = failure.failure;
                }

                Node fallback = failure.children.get(symbol);
                child.failure = fallback == null ? root : fallback;
                child.outputs.addAll(child.failure.outputs);
                queue.add(child);
            }
        }

        return root;
    }

    private char normalize(
            char value,
            boolean caseSensitive
    ) {
        return caseSensitive
                ? value
                : Character.toLowerCase(value);
    }

    private static final class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private final List<OutputPattern> outputs = new ArrayList<>();
        private Node failure;
    }

    private record OutputPattern(String pattern, int length) {
    }
}
