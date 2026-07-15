package de.yuripetukhov.search.plugins.ui.web.task;

import java.util.List;

record CommandStep(List<String> command) {

    CommandStep {
        command = List.copyOf(command);
        if (command.isEmpty()) {
            throw new IllegalArgumentException(
                    "Task command must not be empty"
            );
        }
    }
}
