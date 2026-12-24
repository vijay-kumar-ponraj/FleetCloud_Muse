package fleet.app;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.common.json.DataException;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Runs the command that the first two arguments name, and turns the outcome into an exit status. */
@Component
public class CommandDispatcher {

    private final Map<String, Command> commands;

    public CommandDispatcher(List<Command> commands) {
        // Collecting to a map fails at startup if two commands share a task and a name.
        this.commands = commands.stream()
                .collect(Collectors.toUnmodifiableMap(
                        command -> command.task() + " " + command.name(), Function.identity()));
    }

    /**
     * Writes the answer to {@code out} and any complaint about the arguments to {@code err}. Other
     * failures are thrown to the caller.
     */
    public int dispatch(List<String> arguments, PrintStream out, PrintStream err) {
        Command command = arguments.size() < Constants.CommandDispatcher.COMMAND_WORDS
                ? null
                : commands.get(arguments.get(Constants.CommandDispatcher.TASK_POSITION) + " "
                        + arguments.get(Constants.CommandDispatcher.NAME_POSITION));
        if (command == null) {
            err.println(Constants.CommandDispatcher.UNKNOWN_COMMAND + String.join(" ", arguments));
            err.println(Constants.CommandDispatcher.AVAILABLE_COMMANDS + available());
            return Constants.CommandDispatcher.USAGE_ERROR;
        }
        try {
            command.run(arguments.subList(Constants.CommandDispatcher.COMMAND_WORDS, arguments.size()), out);
            return Constants.CommandDispatcher.SUCCESS;
        } catch (UsageException e) {
            err.println(e.getMessage());
            return Constants.CommandDispatcher.USAGE_ERROR;
        } catch (DataException e) {
            err.println(e.getMessage());
            return Constants.CommandDispatcher.DATA_ERROR;
        }
    }

    private String available() {
        return commands.isEmpty()
                ? Constants.CommandDispatcher.NO_COMMANDS
                : commands.keySet().stream().sorted().collect(Collectors.joining(", "));
    }
}
