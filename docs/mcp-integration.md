# MCP 接入

本插件通过 `site.muyin.picturebed.mcp` 包向 Halo MCP Server 暴露图床实例、相册与图片管理工具。

## 依赖与注册

- `build.gradle`：`ext.mcpServerApiVersion = '1.5.0'`，`compileOnly` 与 `testImplementation` 引入 `run.halo.mcpserver:api`；无测试依赖时补 `spring-boot-starter-test` 与 `junit-platform-launcher`。
- `plugin.yaml`：`spec.pluginDependencies` 声明可选依赖 `"mcp-server?": ">=1.5.0 & <2.0.0"`。
- `PictureBedMcpConfiguration`：`@ConditionalOnClass(name = "run.halo.mcpserver.api.McpToolProvider")` 条件注册 `McpToolSupport`、`PictureBedMcpSettings`（包装 `ReactiveSettingFetcher`）与 `PictureBedMcpToolProvider`。

## 工具清单（4 个，只读 3 个）

| 工具 | 只读 | 说明 |
| --- | --- | --- |
| `list_picture_beds` | 是 | 列出配置了类型的图床实例：`pictureBedId`、名称、类型、是否启用 |
| `list_picture_bed_albums` | 是 | 查询图床相册；仅 `lsky` 有相册，其余返回空列表 |
| `list_picture_bed_images` | 是 | 分页查询图床图片，可按 `albumId`、`keyword` 过滤 |
| `delete_picture_bed_image` | 否 | 按 `imageId` 删除图片，返回 `deleted` 布尔值 |

## 约定

- 工具复用 `CommonQuery`，通过 `ReadOnlyQueryExchange` 注入 `type`、`pictureBedId`、`albumId`、`imageId`、`keyword`、`page`、`size`；分页默认 1/20。
- 输出经 `McpViews` 白名单投影，不输出 `pictureBedToken`、`pictureBedClientId`、`pictureBedClientSecret`、`pictureBedStrategyId` 等凭证；无类型的列表项不展示。
- 失败沿用 `McpToolSupport` 错误映射：400/422 → `INVALID_ARGUMENT`，404 → `NOT_FOUND`，409 → `CONFLICT`，403 → `FORBIDDEN`，超时 → `TOOL_TIMEOUT`，其他 → `INTERNAL`（不泄漏异常正文）。
- 权限由 MCP Server 统一控制，插件内使用 `Mono.just(true)` 占位。

## 验证

```bash
./gradlew test --tests 'site.muyin.picturebed.mcp.*' -q -x processResources -x processUiResources
```

`classes` 依赖 `processUiResources`（前端构建），本地只跑 Java 测试时需跳过。
