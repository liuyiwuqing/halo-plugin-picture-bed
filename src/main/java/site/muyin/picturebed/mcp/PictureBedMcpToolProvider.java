package site.muyin.picturebed.mcp;

import org.springframework.util.LinkedMultiValueMap;
import reactor.core.publisher.Flux;
import run.halo.mcpserver.api.McpToolDefinition;
import run.halo.mcpserver.api.McpToolProvider;
import site.muyin.picturebed.query.CommonQuery;
import site.muyin.picturebed.service.PictureBedService;
import site.muyin.picturebed.vo.PageResult;

import java.util.List;
import java.util.Map;

import static site.muyin.picturebed.mcp.McpSchemas.choice;
import static site.muyin.picturebed.mcp.McpSchemas.fields;
import static site.muyin.picturebed.mcp.McpSchemas.integer;
import static site.muyin.picturebed.mcp.McpSchemas.object;
import static site.muyin.picturebed.mcp.McpSchemas.optionalText;
import static site.muyin.picturebed.mcp.McpSchemas.text;

/** 图床插件 MCP 工具：图床实例、相册、图片列表与删除。 */
public final class PictureBedMcpToolProvider implements McpToolProvider {
    private final McpToolSupport support;
    private final PictureBedService pictureBedService;
    private final PictureBedMcpSettings settings;

    PictureBedMcpToolProvider(McpToolSupport support, PictureBedService pictureBedService,
                              PictureBedMcpSettings settings) {
        this.support = support;
        this.pictureBedService = pictureBedService;
        this.settings = settings;
    }

    @Override
    public Flux<McpToolDefinition> tools() {
        return Flux.just(
                support.tool("list_picture_beds", "列出已配置图床", "List configured picture bed instances that have a type: pictureBedId, name, type and enabled. Read-only.", true, true,
                        object(fields()), McpOutputs.pictureBeds(),
                        args -> settings.config().map(config -> McpViews.pictureBeds(config.getPictureBeds()))),
                support.tool("list_picture_bed_albums", "查询图床相册列表", "List albums of a picture bed instance. Only lsky supports albums; other types return an empty list. Read-only.", true, true,
                        object(fields("type", choice("lsky", "smms", "imgtp", "pan123"),
                                "pictureBedId", text(40), "keyword", optionalText(120)),
                                "type", "pictureBedId"),
                        McpOutputs.albums(),
                        args -> pictureBedService.getAlbumList(query(args))
                                .defaultIfEmpty(List.of())
                                .map(McpViews::albums)),
                support.tool("list_picture_bed_images", "查询图床图片列表", "Page through images of a picture bed instance, optionally filtered by albumId or keyword. Read-only.", true, true,
                        object(fields("page", integer(1, 100_000), "size", integer(1, 100),
                                "type", choice("lsky", "smms", "imgtp", "pan123"),
                                "pictureBedId", text(40), "albumId", optionalText(80),
                                "keyword", optionalText(120)), "type", "pictureBedId"),
                        McpOutputs.imagePage(),
                        args -> pictureBedService.getImageList(query(args))
                                .defaultIfEmpty(new PageResult<>(page(args), size(args), 0, 0, List.of()))
                                .map(McpViews::images)),
                support.tool("delete_picture_bed_image", "删除图床图片", "Delete one image from a picture bed instance by imageId. Not idempotent.", false, false,
                        object(fields("type", choice("lsky", "smms", "imgtp", "pan123"),
                                "pictureBedId", text(40), "imageId", text(200),
                                "albumId", optionalText(80), "keyword", optionalText(120)),
                                "type", "pictureBedId", "imageId"),
                        McpOutputs.deleted(),
                        args -> pictureBedService.deleteImage(query(args))
                                .defaultIfEmpty(false)
                                .map(deleted -> McpViews.values("deleted", deleted))));
    }

    private static CommonQuery query(Map<String, Object> args) {
        var params = new LinkedMultiValueMap<String, String>();
        for (String key : List.of("type", "pictureBedId", "albumId", "imageId", "keyword")) {
            Object value = args.get(key);
            if (value != null && !String.valueOf(value).isBlank()) params.add(key, String.valueOf(value));
        }
        params.add("page", String.valueOf(page(args)));
        params.add("size", String.valueOf(size(args)));
        return new CommonQuery(new ReadOnlyQueryExchange(params));
    }

    private static int page(Map<String, Object> args) {
        return args.get("page") instanceof Number n ? n.intValue() : 1;
    }

    private static int size(Map<String, Object> args) {
        return args.get("size") instanceof Number n ? n.intValue() : 20;
    }
}
