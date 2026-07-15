package de.yuripetukhov.search.plugins.ui.console;

import de.yuripetukhov.search.spi.application.ApplicationEntrypoint;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Map;
import java.util.Objects;

final class ConsoleApplication implements ApplicationEntrypoint {

    private final BufferedReader input;
    private final PrintStream output;
    private final Map<String, ConsoleCommand> commands;
    private final ConsoleCommand unknownCommand;

    ConsoleApplication(
            BufferedReader input,
            PrintStream output,
            Map<String, ConsoleCommand> commands,
            ConsoleCommand unknownCommand
    ) {
        this.input = Objects.requireNonNull(
                input,
                "Input must not be null"
        );
        this.output = Objects.requireNonNull(
                output,
                "Output must not be null"
        );
        this.commands = Map.copyOf(commands);
        this.unknownCommand = Objects.requireNonNull(
                unknownCommand,
                "Unknown command handler must not be null"
        );
    }

    @Override
    public void run() {
        output.println(
                "Search console started. "
                        + "Enter help to see available commands."
        );

        boolean running = true;

        while (running) {
            output.print("> ");
            output.flush();

            String commandLine = readCommand();

            if (commandLine == null) {
                return;
            }

            ParsedCommand parsedCommand =
                    ParsedCommand.parse(commandLine);

            ConsoleCommand command = commands.getOrDefault(
                    parsedCommand.name(),
                    unknownCommand
            );

            running = command.execute(parsedCommand.arguments());
        }
    }

    private String readCommand() {
        try {
            return input.readLine();
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to read console command",
                    exception
            );
        }
    }
}
