package fleet.permissions.cli;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.common.domain.AccessCheck;
import fleet.common.domain.Action;
import fleet.common.domain.ResourceRef;
import fleet.common.domain.ResourceType;
import fleet.permissions.Constants;
import fleet.permissions.service.DataLoader;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class CheckCommand implements Command {

    private final AccessCheck access;
    private final DataLoader loader;

    public CheckCommand(AccessCheck access, DataLoader loader) {
        this.access = access;
        this.loader = loader;
    }

    @Override
    public String task() {
        return Constants.TASK;
    }

    @Override
    public String name() {
        return "check";
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        if (Constants.CheckCommand.ARGUMENT_COUNT != arguments.size()
                || arguments.get(Constants.CheckCommand.ID_POSITION).isBlank()) {
            throw new UsageException(Constants.CheckCommand.USAGE);
        }
        Action action = parse(Action.class, arguments.get(Constants.CheckCommand.ACTION_POSITION));
        ResourceRef resource = new ResourceRef(
                parse(ResourceType.class, arguments.get(Constants.CheckCommand.TYPE_POSITION)),
                arguments.get(Constants.CheckCommand.ID_POSITION));
        loader.load();
        out.print(access.isAllowed(arguments.get(Constants.CheckCommand.USER_ID_POSITION), action, resource)
                ? "allow\n"
                : "deny\n");
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String text) {
        return Arrays.stream(type.getEnumConstants())
                .filter(value -> value.name().toLowerCase(Locale.ROOT).equals(text))
                .findFirst()
                .orElseThrow(() -> new UsageException(Constants.CheckCommand.USAGE));
    }
}
