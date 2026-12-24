package site.muyin.picturebed.mcp;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import run.halo.app.plugin.ReactiveSettingFetcher;
import site.muyin.picturebed.service.PictureBedService;

/** MCP API 由 mcp-server 插件类加载器提供，Provider 不参与组件扫描。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "run.halo.mcpserver.api.McpToolProvider")
public class PictureBedMcpConfiguration {
    @Bean
    McpToolSupport pictureBedMcpToolSupport() {
        return new McpToolSupport();
    }

    @Bean
    PictureBedMcpSettings pictureBedMcpSettings(ReactiveSettingFetcher settingFetcher) {
        return new PictureBedMcpSettings(settingFetcher);
    }

    @Bean
    PictureBedMcpToolProvider pictureBedMcpToolProvider(McpToolSupport support,
                                                        PictureBedService pictureBedService,
                                                        PictureBedMcpSettings settings) {
        return new PictureBedMcpToolProvider(support, pictureBedService, settings);
    }
}
