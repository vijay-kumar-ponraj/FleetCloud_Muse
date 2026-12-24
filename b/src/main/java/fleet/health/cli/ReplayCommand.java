package fleet.health.cli;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.health.Constants;
import fleet.health.service.ReplayService;
import java.io.PrintStream;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** {@code b replay}: prints the incidents and alerts as one line of JSON. */
@Component
public class ReplayCommand implements Command {

    private final ReplayService service;
    private final JsonMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    public ReplayCommand(ReplayService service) {
        this.service = service;
    }

    @Override
    public String task() {
        return Constants.TASK;
    }

    @Override
    public String name() {
        return Constants.ReplayCommand.NAME;
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        if (!arguments.isEmpty()) {
            throw new UsageException(Constants.ReplayCommand.USAGE);
        }
        out.print(mapper.writeValueAsString(service.replay()) + "\n");
    }
}
