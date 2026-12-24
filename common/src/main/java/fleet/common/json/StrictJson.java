package fleet.common.json;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.deser.std.StdScalarDeserializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

/**
 * Makes JSON reading refuse what it would otherwise guess, such as a number where a yes or no belongs, a
 * fraction where a whole number belongs or a field that is given twice.
 */
public final class StrictJson {

    private StrictJson() {}

    public static JsonMapper.Builder apply(JsonMapper.Builder builder) {
        builder.enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        refuse(builder, LogicalType.Textual,
                List.of(CoercionInputShape.Integer, CoercionInputShape.Float, CoercionInputShape.Boolean));
        refuse(builder, LogicalType.Boolean, List.of(CoercionInputShape.Integer, CoercionInputShape.String));
        refuse(builder, LogicalType.Integer,
                List.of(CoercionInputShape.String, CoercionInputShape.Float, CoercionInputShape.Boolean));
        // Jackson reads a number as a timestamp whatever the coercion settings say.
        return builder.addModule(new SimpleModule().addDeserializer(Instant.class, new IsoInstant()));
    }

    private static void refuse(JsonMapper.Builder builder, LogicalType type, List<CoercionInputShape> shapes) {
        builder.withCoercionConfig(type, config -> {
            for (CoercionInputShape shape : shapes) {
                config.setCoercion(shape, CoercionAction.Fail);
            }
        });
    }

    private static final class IsoInstant extends StdScalarDeserializer<Instant> {

        IsoInstant() {
            super(Instant.class);
        }

        @Override
        public Instant deserialize(JsonParser parser, DeserializationContext context) {
            if (JsonToken.VALUE_STRING != parser.currentToken()) {
                return (Instant) context.handleUnexpectedToken(context.constructType(Instant.class), parser);
            }
            String text = parser.getString();
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException e) {
                throw context.weirdStringException(text, Instant.class, "not an ISO 8601 timestamp");
            }
        }
    }
}
