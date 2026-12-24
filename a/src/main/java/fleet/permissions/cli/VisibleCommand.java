package fleet.permissions.cli;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.permissions.Constants;
import fleet.permissions.service.DataLoader;
import fleet.permissions.service.VisibilityService;
import java.io.PrintStream;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class VisibleCommand implements Command {

    private final VisibilityService visibility;
    private final DataLoader loader;

    public VisibleCommand(VisibilityService visibility, DataLoader loader) {
        this.visibility = visibility;
        this.loader = loader;
    }

    @Override
    public String task() {
        return Constants.TASK;
    }

    @Override
    public String name() {
        return "visible";
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        if (arguments.size() != 2 || !"robot".equals(arguments.get(1))) {
            throw new UsageException("Usage: a visible <user_id> robot");
        }
        loader.load();
        visibility.visibleRobotIds(arguments.get(0)).forEach(id -> out.print(id + "\n"));
    }
}
