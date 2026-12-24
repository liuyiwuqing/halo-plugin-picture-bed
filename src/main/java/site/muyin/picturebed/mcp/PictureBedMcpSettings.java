package site.muyin.picturebed.mcp;

import reactor.core.publisher.Mono;
import run.halo.app.plugin.ReactiveSettingFetcher;
import site.muyin.picturebed.config.PictureBedConfig;

/** 读取图床配置，供工具列表展示实例；与各服务实现共用同一配置组。 */
final class PictureBedMcpSettings {
    private final ReactiveSettingFetcher settingFetcher;

    PictureBedMcpSettings(ReactiveSettingFetcher settingFetcher) {
        this.settingFetcher = settingFetcher;
    }

    Mono<PictureBedConfig> config() {
        return settingFetcher.fetch(PictureBedConfig.GROUP, PictureBedConfig.class)
                .defaultIfEmpty(new PictureBedConfig());
    }
}
