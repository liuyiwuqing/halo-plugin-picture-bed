package site.muyin.picturebed.mcp;

import run.halo.mcpserver.api.McpToolException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 工具仅接受明确字段；直接调用 Handler 时也执行同样的输入校验。 */
final class McpSchemas {
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);

    private McpSchemas() {
    }

    static Map<String, Object> object(Map<String, Object> properties, String... required) {
        return Map.of("type", "object", "properties", properties,
                "required", List.of(required), "additionalProperties", false);
    }

    static Map<String, Object> fields(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
        return map;
    }

    static Map<String, Object> text(int max) {
        return Map.of("type", "string", "minLength", 1, "maxLength", max);
    }

    static Map<String, Object> optionalText(int max) {
        return Map.of("type", "string", "maxLength", max);
    }

    static Map<String, Object> integer(long min, long max) {
        return Map.of("type", "integer", "minimum", min, "maximum", max);
    }

    static Map<String, Object> money() {
        return Map.of("type", "number", "minimum", 0, "multipleOf", 0.01);
    }

    static Map<String, Object> choice(Object... values) {
        var options = java.util.Arrays.stream(values)
                .map(value -> value instanceof Enum<?> e ? e.name() : value).toList();
        return Map.of("type", options.get(0) instanceof Number ? "integer" : "string", "enum", options);
    }

    static Map<String, Object> bool() {
        return Map.of("type", "boolean");
    }

    static Map<String, Object> stringArray(int maxItems) {
        return Map.of("type", "array", "maxItems", maxItems,
                "items", Map.of("type", "string", "minLength", 1, "maxLength", 1024));
    }

    static Map<String, Object> paged(Map<String, Object> filters) {
        var result = fields("page", integer(1, 100_000), "size", integer(1, 100));
        result.putAll(filters);
        return object(result);
    }

    static Map<String, Object> dateFilters() {
        return fields("dateStart", text(19), "dateEnd", text(19));
    }

    static Map<String, Object> pageOutput(Map<String, Object> item) {
        return object(fields("page", integer(1, Integer.MAX_VALUE), "size", integer(1, 100),
                "total", integer(0, Long.MAX_VALUE), "items", Map.of("type", "array", "items", item),
                "hasNext", bool(), "hasPrevious", bool()),
                "page", "size", "total", "items", "hasNext", "hasPrevious");
    }

    @SuppressWarnings("unchecked")
    static void validate(Map<String, Object> schema, Object value) {
        String type = (String) schema.get("type");
        if (value == null) throw invalid("Null arguments are not supported");
        switch (type) {
            case "object" -> {
                if (!(value instanceof Map<?, ?> map)) throw invalid("Expected an object");
                var properties = (Map<String, Object>) schema.getOrDefault("properties", Map.of());
                for (String key : (List<String>) schema.getOrDefault("required", List.of())) {
                    if (!map.containsKey(key)) throw invalid("Missing field: " + key);
                }
                for (var entry : map.entrySet()) {
                    Object field = properties.get(entry.getKey());
                    if (field == null) throw invalid("Unknown field: " + entry.getKey());
                    validate((Map<String, Object>) field, entry.getValue());
                }
            }
            case "array" -> {
                if (!(value instanceof List<?> list)) throw invalid("Expected an array");
                if (list.size() > ((Number) schema.getOrDefault("maxItems", Integer.MAX_VALUE)).intValue()) {
                    throw invalid("Too many items");
                }
                for (Object item : list) validate((Map<String, Object>) schema.get("items"), item);
            }
            case "string" -> {
                if (!(value instanceof String s)) throw invalid("Expected a string");
                if (s.length() < ((Number) schema.getOrDefault("minLength", 0)).intValue()
                        || s.length() > ((Number) schema.getOrDefault("maxLength", Integer.MAX_VALUE)).intValue()
                        || (schema.containsKey("minLength") && s.isBlank())) throw invalid("Invalid string length");
            }
            case "number", "integer" -> {
                if (!(value instanceof Number)) throw invalid("Expected a number");
                BigDecimal number;
                try { number = new BigDecimal(value.toString()); }
                catch (NumberFormatException e) { throw invalid("Number must be finite"); }
                if ("integer".equals(type) && number.stripTrailingZeros().scale() > 0) throw invalid("Expected an integer");
                if (schema.containsKey("minimum") && number.compareTo(decimal(schema.get("minimum"))) < 0
                        || schema.containsKey("maximum") && number.compareTo(decimal(schema.get("maximum"))) > 0
                        || schema.containsKey("multipleOf") && number.remainder(decimal(schema.get("multipleOf"))).signum() != 0) {
                    throw invalid("Number is outside the allowed range or precision");
                }
            }
            case "boolean" -> { if (!(value instanceof Boolean)) throw invalid("Expected a boolean"); }
            default -> throw new IllegalStateException("Unsupported input schema type: " + type);
        }
        if (schema.containsKey("enum")) {
            boolean allowed = ((List<?>) schema.get("enum")).stream().anyMatch(item ->
                    item instanceof Number && value instanceof Number
                            ? decimal(item).compareTo(decimal(value)) == 0 : item.equals(value));
            if (!allowed) throw invalid("Unsupported enum value");
        }
    }

    static BigDecimal decimal(Object value) {
        return new BigDecimal(value.toString());
    }

    static void dateRange(Map<String, Object> args, int maxDays) {
        if (!args.containsKey("dateStart") && !args.containsKey("dateEnd")) return;
        if (!args.containsKey("dateStart") || !args.containsKey("dateEnd")) throw invalid("Both dateStart and dateEnd are required");
        var start = LocalDateTime.parse((String) args.get("dateStart"), TIME);
        var end = LocalDateTime.parse((String) args.get("dateEnd"), TIME);
        if (end.isBefore(start) || Duration.between(start, end).compareTo(Duration.ofDays(maxDays)) > 0) {
            throw invalid("Invalid date range; maximum " + maxDays + " days");
        }
    }

    static McpToolException invalid(String message) {
        return new McpToolException("INVALID_ARGUMENT", message);
    }
}
