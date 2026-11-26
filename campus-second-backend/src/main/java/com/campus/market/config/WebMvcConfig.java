package com.campus.market.config;

import com.campus.market.interceptor.AuthInterceptor;
import com.campus.market.util.UploadPathResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.lang.NonNull;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${upload.path}")
    private String uploadPath;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 只拦 /api/**；下面这些是不需要登录就能访问的
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/v1/auth/register",
                        "/api/v1/auth/login",
                        // 闲置浏览：列表、详情、评价列表都要免登录
                        "/api/v1/products",
                        "/api/v1/products/*",
                        "/api/v1/products/*/reviews",
                        // 卖家口碑：买家在下单前要能看，必须免登录
                        "/api/v1/sellers/**",
                        // 平台内容：首页轮播图、公告条、站点名与客服方式
                        "/api/v1/banners",
                        "/api/v1/announcements",
                        "/api/v1/settings"
                );
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Path 解析交给 UploadPathResolver，原因见该类的说明：
        // upload.path 写的是相对路径，直接按工作目录解析会随启动方式变化，
        // 导致 /uploads/** 全部 404（图片出不来）。
        Path uploadDir = UploadPathResolver.resolve(uploadPath);

        // Windows 下路径分隔符是反斜杠，直接拼成 "file:F:\a\b" 不是合法资源地址，
        // 统一转成正斜杠。
        String location = "file:" + uploadDir.toString().replace('\\', '/') + "/";

        log.info("静态资源映射: /uploads/** -> {}", location);
        if (!uploadDir.toFile().isDirectory()) {
            log.warn("上传目录不存在: {}（上传图片时会自动创建）", uploadDir);
        }

        ResourceHandlerRegistration registration = registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);

        // 上传的图片文件名可能是中文，而且是已经挂在这个路径前缀下的地址，
        // 只能自己按 UTF-8 解码再落到文件系统，不能依赖 Tomcat 的 URI 解码，
        // 否则 /uploads/白T恤.png 会变成一片 404。
        registration.resourceChain(false).addResolver(new UploadResourceResolver());
    }

    /**
     * 把 /uploads/ 后面的路径解码成真实文件名再读磁盘。
     *
     * <p>中文文件名进到这里还是 {@code %E7%99%BDT%E6%81%A4.png} 这种百分号编码，
     * 直接按字面量找文件必然找不到。文件真的存在就自己返回，
     * 其余情况交回默认解析器。
     */
    private static class UploadResourceResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(@NonNull String resourcePath, @NonNull Resource location) throws IOException {
            for (String candidate : candidates(resourcePath)) {
                Resource resource = super.getResource(candidate, location);
                if (resource != null) {
                    log.debug("uploads 命中: {} -> {}", resourcePath, candidate);
                    return resource;
                }
            }
            return null;
        }

        /** 依次尝试：URL 解码后 / 原文 / ISO-8859-1 误读后的 UTF-8 还原。 */
        private static String[] candidates(String resourcePath) {
            String urlDecoded = decodeUrl(resourcePath);
            String latinFixed = new String(resourcePath.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
            return urlDecoded.equals(resourcePath) ? new String[] { resourcePath, latinFixed }
                    : new String[] { urlDecoded, resourcePath, latinFixed };
        }

        private static String decodeUrl(String value) {
            try {
                return URLDecoder.decode(value, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                // 不是合法的百分号编码，按原样用
                return value;
            }
        }
    }
}
