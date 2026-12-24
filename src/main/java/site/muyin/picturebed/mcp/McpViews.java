package site.muyin.picturebed.mcp;

import site.muyin.picturebed.config.PictureBedConfig;
import site.muyin.picturebed.vo.AlbumVO;
import site.muyin.picturebed.vo.ImageVO;
import site.muyin.picturebed.vo.PageResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 输出白名单，不输出图床 token、clientId、clientSecret、策略 ID 等凭证信息。 */
final class McpViews {
    private McpViews() {
    }

    static Map<String, Object> values(Object... pairs) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            Object value = pairs[i + 1];
            if (value != null) result.put((String) pairs[i], value instanceof Enum<?> e ? e.name() : value);
        }
        return result;
    }

    static Map<String, Object> pictureBeds(List<PictureBedConfig.PictureBed> beds) {
        return values("items", beds == null ? List.of() : beds.stream()
                .filter(b -> b.getPictureBedType() != null)
                .map(b -> values("pictureBedId", b.getPictureBedId(), "pictureBedName", b.getPictureBedName(),
                        "pictureBedType", b.getPictureBedType(), "pictureBedEnabled", b.getPictureBedEnabled()))
                .toList());
    }

    static Map<String, Object> album(AlbumVO a) {
        return values("id", a.getId(), "name", a.getName(), "description", a.getDescription());
    }

    static Map<String, Object> albums(List<AlbumVO> albums) {
        return values("items", albums == null ? List.of()
                : albums.stream().map(McpViews::album).toList());
    }

    static Map<String, Object> image(ImageVO i) {
        return values("id", i.getId(), "url", i.getUrl(), "name", i.getName(),
                "mediaType", i.getMediaType(), "size", i.getSize(), "width", i.getWidth(),
                "height", i.getHeight());
    }

    static Map<String, Object> images(PageResult<ImageVO> page) {
        return values("page", page.getPage(), "size", page.getSize(),
                "totalCount", page.getTotalCount(), "totalPages", page.getTotalPages(),
                "items", page.getList() == null ? List.of()
                        : page.getList().stream().map(McpViews::image).toList());
    }
}
