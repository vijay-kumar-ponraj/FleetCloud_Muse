package fleet.permissions.cli;

import fleet.common.cli.Command;
import fleet.common.domain.AccessCheck;
import fleet.permissions.service.DataLoader;
import java.io.PrintStream;
import java.util.List;

public class CheckCommand implements Command {

    public CheckCommand(AccessCheck access, DataLoader loader) {}

    @Override
    public String task() {
        return "a";
    }

    @Override
    public String name() {
        return "check";
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        throw new UnsupportedOperationException();
    }
}
