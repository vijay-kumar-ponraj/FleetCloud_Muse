package fleet.releases.cli;

import fleet.releases.domain.StartTimes;
import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.releases.Constants;
import fleet.releases.domain.Wave;
import fleet.releases.service.ReleaseService;
import java.io.PrintStream;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** {@code c plan <start>}: prints the waves of a rollout as one line of JSON. */
@Component
public class PlanCommand implements Command {

    record Plan(List<Wave> waves) {}

    private final ReleaseService service;
    private final JsonMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    public PlanCommand(ReleaseService service) {
        this.service = service;
    }

    @Override
    public String task() {
        return Constants.TASK;
    }

    @Override
    public String name() {
        return Constants.PlanCommand.NAME;
    }

    @Override
    public void run(List<String> arguments, PrintStream out) {
        if (Constants.PlanCommand.ARGUMENT_COUNT != arguments.size()) {
            throw new UsageException(Constants.PlanCommand.USAGE);
        }
        Instant start = parse(arguments.get(Constants.PlanCommand.START_POSITION));
        if (!StartTimes.isSupported(start)) {
            throw new UsageException(Constants.PlanCommand.USAGE);
        }
        out.print(mapper.writeValueAsString(new Plan(service.plan(start))) + "\n");
    }

    private static Instant parse(String text) {
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException e) {
            throw new UsageException(Constants.PlanCommand.USAGE);
        }
    }
}
