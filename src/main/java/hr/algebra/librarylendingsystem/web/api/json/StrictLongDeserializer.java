package hr.algebra.librarylendingsystem.web.api.json;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

public class StrictLongDeserializer
        extends StdScalarDeserializer<Long> {

    public StrictLongDeserializer() {
        super(Long.class);
    }

    @Override
    public Long deserialize(
            JsonParser parser,
            DeserializationContext context
    ) throws JacksonException {

        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return context.reportInputMismatch(
                    Long.class,
                    "Identifier must be a JSON integer."
            );
        }

        return parser.getLongValue();
    }
}