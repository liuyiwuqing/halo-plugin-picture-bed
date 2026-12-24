package site.muyin.picturebed.mcp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import run.halo.app.plugin.ReactiveSettingFetcher;
import run.halo.mcpserver.api.McpToolDefinition;
import run.halo.mcpserver.api.McpToolInvocation;
import run.halo.mcpserver.api.McpToolResult;
import site.muyin.picturebed.config.PictureBedConfig;
import site.muyin.picturebed.query.CommonQuery;
import site.muyin.picturebed.service.PictureBedService;
import site.muyin.picturebed.vo.AlbumVO;
import site.muyin.picturebed.vo.ImageVO;
import site.muyin.picturebed.vo.PageResult;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureBedMcpToolProviderTest {
    @Mock
    private PictureBedService pictureBedService;
    @Mock
    private ReactiveSettingFetcher settingFetcher;

    private List<McpToolDefinition> tools;

    @BeforeEach
    void setup() {
        tools = new PictureBedMcpToolProvider(new McpToolSupport(), pictureBedService,
                new PictureBedMcpSettings(settingFetcher)).tools().collectList().block();
    }

    private McpToolResult invoke(String name, Map<String, Object> args) {
        return tools.stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow()
                .handler().execute(new McpToolInvocation(name, args)).block();
    }

    private static void assertError(McpToolResult result, String code) {
        assertTrue(result.error());
        assertEquals(code, ((Map<?, ?>) result.structuredContent().get("error")).get("code"));
    }

    @Test
    void registersToolsAndAnnotations() {
        assertEquals(4, tools.size());
        assertEquals(3, tools.stream().filter(t -> t.annotations().readOnlyHint()).count());
        var delete = tools.stream().filter(t -> t.name().equals("delete_picture_bed_image")).findFirst().orElseThrow();
        assertFalse(delete.annotations().readOnlyHint());
        assertTrue(delete.annotations().destructiveHint());
        assertEquals(List.of("list_picture_beds", "list_picture_bed_albums", "list_picture_bed_images",
                        "delete_picture_bed_image"),
                tools.stream().map(McpToolDefinition::name).toList());
    }

    @Test
    void validationErrorsMapToInvalidArgument() {
        assertError(invoke("list_picture_bed_albums", Map.of("pictureBedId", "1")), "INVALID_ARGUMENT");
        assertError(invoke("list_picture_bed_images", Map.of("type", "unknown", "pictureBedId", "1")),
                "INVALID_ARGUMENT");
        assertError(invoke("delete_picture_bed_image", Map.of("type", "lsky")), "INVALID_ARGUMENT");
        assertError(invoke("list_picture_bed_images", Map.of("type", "lsky", "pictureBedId", "1", "page", 0)),
                "INVALID_ARGUMENT");
    }

    @Test
    void listPictureBedsHidesCredentialsAndEmptyTypeRows() {
        var config = new PictureBedConfig();
        var lsky = new PictureBedConfig.PictureBed()
                .setPictureBedId("1").setPictureBedName("兰空").setPictureBedType("lsky")
                .setPictureBedEnabled(true).setPictureBedToken("secret-token")
                .setPictureBedStrategyId("9").setPictureBedClientId("cid").setPictureBedClientSecret("csecret");
        var draft = new PictureBedConfig.PictureBed().setPictureBedName("草稿");
        config.setPictureBeds(List.of(lsky, draft));
        when(settingFetcher.fetch(PictureBedConfig.GROUP, PictureBedConfig.class)).thenReturn(Mono.just(config));

        var result = invoke("list_picture_beds", Map.of());
        assertFalse(result.error());
        var items = (List<?>) result.structuredContent().get("items");
        assertEquals(1, items.size());
        var bed = (Map<?, ?>) items.get(0);
        assertEquals("兰空", bed.get("pictureBedName"));
        assertEquals("lsky", bed.get("pictureBedType"));
        assertEquals(true, bed.get("pictureBedEnabled"));
        assertFalse(bed.containsKey("pictureBedToken"));
        assertFalse(bed.containsKey("pictureBedClientSecret"));
    }

    @Test
    void listPictureBedsReturnsEmptyWhenNoConfig() {
        when(settingFetcher.fetch(PictureBedConfig.GROUP, PictureBedConfig.class)).thenReturn(Mono.empty());
        var result = invoke("list_picture_beds", Map.of());
        assertFalse(result.error());
        assertEquals(List.of(), result.structuredContent().get("items"));
    }

    @Test
    void albumListDelegatesQueryAndReturnsEmptyList() {
        var album = new AlbumVO().setId("a1").setName("封面").setDescription("站点封面");
        when(pictureBedService.getAlbumList(any())).thenReturn(Mono.just(List.of(album)));

        var result = invoke("list_picture_bed_albums", Map.of("type", "lsky", "pictureBedId", "1",
                "keyword", "封面"));
        assertFalse(result.error());
        var items = (List<?>) result.structuredContent().get("items");
        assertEquals("a1", ((Map<?, ?>) items.get(0)).get("id"));
        var captor = ArgumentCaptor.forClass(CommonQuery.class);
        verify(pictureBedService).getAlbumList(captor.capture());
        assertEquals("lsky", captor.getValue().getType());
        assertEquals("1", captor.getValue().getPictureBedId());
        assertEquals("封面", captor.getValue().getKeyword());

        when(pictureBedService.getAlbumList(any())).thenReturn(Mono.empty());
        var empty = invoke("list_picture_bed_albums", Map.of("type", "smms", "pictureBedId", "2"));
        assertFalse(empty.error());
        assertEquals(List.of(), empty.structuredContent().get("items"));
    }

    @Test
    void imageListPassesPaginationAndMapsPage() {
        var image = new ImageVO().setId("i1").setUrl("https://img.example.com/1.png")
                .setName("1.png").setMediaType("image/png").setSize(12.5f).setWidth(800).setHeight(600);
        when(pictureBedService.getImageList(any()))
                .thenReturn(Mono.just(new PageResult<>(2, 5, 11, 3, List.of(image))));

        var result = invoke("list_picture_bed_images", Map.of("type", "lsky", "pictureBedId", "1",
                "albumId", "a1", "page", 2, "size", 5));
        assertFalse(result.error());
        assertEquals(11, ((Number) result.structuredContent().get("totalCount")).intValue());
        assertEquals(2, ((Number) result.structuredContent().get("page")).intValue());
        var items = (List<?>) result.structuredContent().get("items");
        var row = (Map<?, ?>) items.get(0);
        assertEquals("https://img.example.com/1.png", row.get("url"));
        assertEquals(800, ((Number) row.get("width")).intValue());

        var captor = ArgumentCaptor.forClass(CommonQuery.class);
        verify(pictureBedService).getImageList(captor.capture());
        assertEquals("a1", captor.getValue().getAlbumId());
        assertEquals(2, captor.getValue().getPage());
        assertEquals(5, captor.getValue().getSize());
        assertEquals("lsky", captor.getValue().getType());
    }

    @Test
    void imageListFillsEmptyPage() {
        when(pictureBedService.getImageList(any())).thenReturn(Mono.empty());
        var result = invoke("list_picture_bed_images", Map.of("type", "imgtp", "pictureBedId", "3"));
        assertFalse(result.error());
        assertEquals(0, ((Number) result.structuredContent().get("totalCount")).intValue());
        assertEquals(1, ((Number) result.structuredContent().get("page")).intValue());
        assertEquals(List.of(), result.structuredContent().get("items"));
    }

    @Test
    void deleteImageReturnsDeletedFlagAndHandlesErrors() {
        when(pictureBedService.deleteImage(any())).thenReturn(Mono.just(true));
        var deleted = invoke("delete_picture_bed_image", Map.of("type", "lsky", "pictureBedId", "1",
                "imageId", "i1"));
        assertFalse(deleted.error());
        assertEquals(true, deleted.structuredContent().get("deleted"));
        var captor = ArgumentCaptor.forClass(CommonQuery.class);
        verify(pictureBedService).deleteImage(captor.capture());
        assertEquals("i1", captor.getValue().getImageId());

        when(pictureBedService.deleteImage(any())).thenReturn(Mono.empty());
        var notDeleted = invoke("delete_picture_bed_image", Map.of("type", "lsky", "pictureBedId", "1",
                "imageId", "i1"));
        assertFalse(notDeleted.error());
        assertEquals(false, notDeleted.structuredContent().get("deleted"));

        when(pictureBedService.deleteImage(any())).thenReturn(Mono.error(new IllegalArgumentException("bad")));
        assertError(invoke("delete_picture_bed_image", Map.of("type", "lsky", "pictureBedId", "1",
                "imageId", "i1")), "INVALID_ARGUMENT");
    }
}
