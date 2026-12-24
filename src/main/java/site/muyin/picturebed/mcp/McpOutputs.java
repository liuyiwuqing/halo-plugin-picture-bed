package site.muyin.picturebed.mcp;

import java.util.Map;

import static site.muyin.picturebed.mcp.McpSchemas.fields;
import static site.muyin.picturebed.mcp.McpSchemas.object;

final class McpOutputs {
    private McpOutputs() {
    }

    static Map<String, Object> type(String type) {
        return Map.of("type", type);
    }

    static Map<String, Object> model(String strings, String integers, String numbers, String booleans) {
        var properties = fields();
        add(properties, strings, "string");
        add(properties, integers, "integer");
        add(properties, numbers, "number");
        add(properties, booleans, "boolean");
        return object(properties);
    }

    private static void add(Map<String, Object> properties, String names, String type) {
        if (!names.isBlank()) for (String name : names.split(" ")) properties.put(name, type(type));
    }

    static Map<String, Object> arrayOf(Map<String, Object> item) {
        return Map.of("type", "array", "items", item);
    }

    static Map<String, Object> pictureBed() {
        return model("pictureBedId pictureBedName pictureBedType", "", "", "pictureBedEnabled");
    }

    static Map<String, Object> pictureBeds() {
        return object(fields("items", arrayOf(pictureBed())), "items");
    }

    static Map<String, Object> album() {
        return model("id name description", "", "", "");
    }

    static Map<String, Object> albums() {
        return object(fields("items", arrayOf(album())), "items");
    }

    static Map<String, Object> image() {
        return model("id url name mediaType", "width height", "size", "");
    }

    static Map<String, Object> imagePage() {
        return object(fields("page", type("integer"), "size", type("integer"),
                "totalCount", type("integer"), "totalPages", type("integer"),
                "items", arrayOf(image())), "page", "size", "totalCount", "totalPages", "items");
    }

    static Map<String, Object> deleted() {
        return model("", "", "", "deleted");
    }
}
