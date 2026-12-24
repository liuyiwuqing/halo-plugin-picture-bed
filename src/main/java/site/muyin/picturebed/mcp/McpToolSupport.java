package site.muyin.picturebed.mcp;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import run.halo.mcpserver.api.McpToolAnnotations;
import run.halo.mcpserver.api.McpToolDefinition;
import run.halo.mcpserver.api.McpToolException;
import run.halo.mcpserver.api.McpToolResult;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

/**
 * 图床插件没有专用授权开关；Halo MCP Server 负责访问密钥与逐工具授权，
 * 这里保留统一入口，便于后续接入插件级授权检查。
 */
final class McpToolSupport {
    McpToolDefinition tool(String name, String title, String description, boolean readOnly,
                           boolean idempotent, Map<String, Object> input, Map<String, Object> output,
                           Function<Map<String, Object>, Mono<Map<String, Object>>> handler) {
        return McpToolDefinition.builder().name(name).title(title).description(description)
                .displayTitle(title).displayDescription(description).inputSchema(input).outputSchema(output)
                .annotations(new McpToolAnnotations(readOnly, !readOnly && !name.startsWith("create_"),
                        readOnly || idempotent, false, title))
                .permission(invocation -> Mono.just(true))
                .handler(invocation -> Mono.defer(() -> {
                    McpSchemas.validate(input, invocation.arguments());
                    return handler.apply(invocation.arguments());
                }).switchIfEmpty(Mono.error(new McpToolException("NOT_FOUND", "记录不存在")))
                        .map(McpToolResult::success)
                        .subscribeOn(Schedulers.boundedElastic()).timeout(Duration.ofMillis(4500))
                        .onErrorResume(error -> Mono.just(error(error, !readOnly))))
                .build();
    }

    static <T> Mono<T> required(Mono<T> value) {
        return value.switchIfEmpty(Mono.error(new McpToolException("NOT_FOUND", "记录不存在")));
    }

    /** 分页参数与筛选条件转为只读查询所需的 query params，dateStart/dateEnd 对应 Halo 的 date.start/date.end。 */
    static MultiValueMap<String, String> queryArgs(Map<String, Object> args) {
        var params = new LinkedMultiValueMap<String, String>();
        params.set("page", String.valueOf(args.getOrDefault("page", 1)));
        params.set("size", String.valueOf(args.getOrDefault("size", 20)));
        args.forEach((key, value) -> {
            if ("dateStart".equals(key)) params.set("date.start", value.toString());
            else if ("dateEnd".equals(key)) params.set("date.end", value.toString());
            else params.set(key, value instanceof Number
                    ? McpSchemas.decimal(value).stripTrailingZeros().toPlainString() : value.toString());
        });
        return params;
    }

    static McpToolResult error(Throwable error, boolean write) {
        if (error instanceof McpToolException tool) return McpToolResult.error(tool.code(), tool.getMessage());
        if (error instanceof TimeoutException) return McpToolResult.error("TOOL_TIMEOUT", write
                ? "写入结果尚未确认，请先查询记录" : "查询超时，请缩小筛选范围");
        if (error instanceof OptimisticLockingFailureException) return McpToolResult.error("CONFLICT", "记录已变化，请重新读取");
        if (error instanceof AccessDeniedException) return McpToolResult.error("FORBIDDEN", "操作无权限");
        if (error instanceof IllegalArgumentException || error instanceof java.time.DateTimeException
                || error instanceof ArithmeticException) return McpToolResult.error("INVALID_ARGUMENT", "参数格式、范围或精度无效");
        if (error instanceof ResponseStatusException status) {
            String code = switch (status.getStatusCode().value()) {
                case 400, 422 -> "INVALID_ARGUMENT";
                case 401, 403 -> "FORBIDDEN";
                case 404 -> "NOT_FOUND";
                case 409 -> "CONFLICT";
                default -> "INTERNAL";
            };
            return McpToolResult.error(code, status.getReason());
        }
        // 不透出第三方异常正文，避免配置中的凭据或地址进入 Agent 上下文。
        return McpToolResult.error("INTERNAL", write ? "操作失败，请查询记录；可能存在部分写入" : "会员扩展查询失败");
    }
}
