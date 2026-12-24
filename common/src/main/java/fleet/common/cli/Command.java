package fleet.common.cli;

import java.io.PrintStream;
import java.util.List;

/** One command, run as {@code <task> <name> [arguments]}. */
public interface Command {

    /** The task argument, which is a, b or c. */
    String task();

    String name();

    /**
     * Runs the command and writes only the answer to {@code out}.
     *
     * @param arguments the arguments that follow the command name
     * @throws UsageException if the arguments are wrong
     */
    void run(List<String> arguments, PrintStream out);
}
