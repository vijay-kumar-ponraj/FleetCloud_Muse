package fleet.permissions.cli;

import fleet.common.cli.Command;
import fleet.permissions.service.DataLoader;
import fleet.permissions.service.VisibilityService;
import java.io.PrintStream;
import java.util.List;

public class VisibleCommand implements Command {

    public VisibleCommand(VisibilityService visibility, DataLoader loader) {}

    @Override
    public String task() {
        return "a";
    }

    @Override
    public String name() {
        return "visible";
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        throw new UnsupportedOperationException();
    }
}
