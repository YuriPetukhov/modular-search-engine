package de.yuripetukhov.search.plugins.ui.console;

@FunctionalInterface
interface ConsoleCommand {

    boolean execute(String arguments);
}
