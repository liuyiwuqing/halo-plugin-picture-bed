package site.muyin.picturebed.mcp;

import org.springframework.context.ApplicationContext;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.codec.multipart.Part;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.security.Principal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 供 Query 类读取分页与筛选参数的只读 exchange，仅实现分页/排序查询实际使用到的 request 与 attributes。
 * 不含请求体，也不支持响应写入。
 */
final class ReadOnlyQueryExchange implements ServerWebExchange {
    private final QueryRequest request;
    private final Map<String, Object> attributes = new LinkedHashMap<>();

    ReadOnlyQueryExchange(MultiValueMap<String, String> params) {
        this.request = new QueryRequest(new LinkedMultiValueMap<>(params));
    }

    @Override
    public ServerHttpRequest getRequest() {
        return request;
    }

    @Override
    public ServerHttpResponse getResponse() {
        throw new UnsupportedOperationException("只读查询 exchange 不支持响应写入");
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getAttribute(String name) {
        return (T) attributes.get(name);
    }

    @Override
    public <T> T getRequiredAttribute(String name) {
        return getAttribute(name);
    }

    @Override
    public <T> T getAttributeOrDefault(String name, T defaultValue) {
        T value = getAttribute(name);
        return value == null ? defaultValue : value;
    }

    @Override
    public Mono<WebSession> getSession() {
        return Mono.empty();
    }

    @Override
    public <T extends Principal> Mono<T> getPrincipal() {
        return Mono.empty();
    }

    @Override
    public Mono<MultiValueMap<String, String>> getFormData() {
        return Mono.empty();
    }

    @Override
    public Mono<MultiValueMap<String, Part>> getMultipartData() {
        return Mono.empty();
    }

    @Override
    public LocaleContext getLocaleContext() {
        return null;
    }

    @Override
    public ApplicationContext getApplicationContext() {
        return null;
    }

    @Override
    public boolean isNotModified() {
        return false;
    }

    @Override
    public boolean checkNotModified(Instant lastModified) {
        return false;
    }

    @Override
    public boolean checkNotModified(String etag) {
        return false;
    }

    @Override
    public boolean checkNotModified(String etag, Instant lastModified) {
        return false;
    }

    @Override
    public String transformUrl(String url) {
        return url;
    }

    @Override
    public void addUrlTransformer(Function<String, String> transformer) {
    }

    @Override
    public String getLogPrefix() {
        return "mcp-read-only-query";
    }

    private static final class QueryRequest implements ServerHttpRequest {
        private final MultiValueMap<String, String> queryParams;
        private final HttpHeaders headers = new HttpHeaders();

        QueryRequest(MultiValueMap<String, String> queryParams) {
            this.queryParams = queryParams;
        }

        @Override
        public HttpMethod getMethod() {
            return HttpMethod.GET;
        }

        @Override
        public URI getURI() {
            return URI.create("/");
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }

        @Override
        public String getId() {
            return "mcp-read-only-query";
        }

        @Override
        public RequestPath getPath() {
            return RequestPath.parse("/", null);
        }

        @Override
        public MultiValueMap<String, String> getQueryParams() {
            return queryParams;
        }

        @Override
        public MultiValueMap<String, HttpCookie> getCookies() {
            return new LinkedMultiValueMap<>();
        }

        @Override
        public Map<String, Object> getAttributes() {
            return Map.of();
        }

        @Override
        public reactor.core.publisher.Flux<org.springframework.core.io.buffer.DataBuffer> getBody() {
            return reactor.core.publisher.Flux.empty();
        }
    }
}
