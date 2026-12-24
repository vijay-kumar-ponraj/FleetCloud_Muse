package fleet.releases.cli;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.releases.Constants;
import fleet.releases.service.ReleaseService;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** {@code c diff <old> <new>}: prints the files to add, change and remove. */
@Component
public class DiffCommand implements Command {

    private final ReleaseService service;

    public DiffCommand(ReleaseService service) {
        this.service = service;
    }

    @Override
    public String task() {
        return Constants.TASK;
    }

    @Override
    public String name() {
        return Constants.DiffCommand.NAME;
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        if (Constants.DiffCommand.ARGUMENT_COUNT != arguments.size()) {
            throw new UsageException(Constants.DiffCommand.USAGE);
        }
        service.diff(
                        arguments.get(Constants.DiffCommand.OLD_POSITION),
                        arguments.get(Constants.DiffCommand.NEW_POSITION))
                .forEach(change -> out.print(
                        change.kind().name().toLowerCase(Locale.ROOT) + " " + change.path() + "\n"));
    }
}
