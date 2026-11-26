package com.campus.market.util;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 上传目录解析工具。
 *
 * <p>配置项 {@code upload.path} 写的是相对路径（默认 {@code ./uploads}），
 * 但相对路径是相对「进程的工作目录」解析的，而这个工作目录并不稳定：
 * <ul>
 *   <li>在 IDEA 里直接运行启动类，默认工作目录是<b>项目根目录</b>（校园二手交易平台/）；</li>
 *   <li>在命令行 {@code cd 后端} 之后再运行，工作目录是<b>后端目录</b>。</li>
 * </ul>
 *
 * <p>之前就是踩了这个坑：工作目录是项目根时 {@code ./uploads} 指向
 * {@code 校园二手交易平台/uploads}（不存在），而图片其实都放在 {@code 校园二手交易平台/后端/uploads}，
 * 结果是「上传成功、静态映射也注册了，但访问 /uploads/** 一律 404，前端一片破图」。
 *
 * <p>所以这里不再依赖工作目录，而是以<b>当前类的字节码位置</b>为锚点推算模块根目录：
 * <pre>
 * 开发期（classpath 指向 target/classes）：
 *   .../后端/target/classes  →  上两级  →  .../后端   →  再拼 upload.path
 * 打包后（classpath 指向 jar）：
 *   .../xxx.jar  →  所在目录        →  再拼 upload.path
 * </pre>
 * 这样无论从哪个目录启动，解析出的上传目录都是同一个，稳定可预期。
 */
public final class UploadPathResolver {

    private UploadPathResolver() {
    }

    /**
     * 解析上传目录的绝对路径。
     *
     * @param configuredPath 配置项 upload.path 的值，允许绝对路径或相对路径
     * @return 规范化后的绝对路径（不保证该目录已经存在）
     */
    public static Path resolve(String configuredPath) {
        Path configured = Paths.get(configuredPath);

        // 显式配了绝对路径，以配置为准
        if (configured.isAbsolute()) {
            return configured.normalize();
        }

        // 相对路径：以模块根目录为基准
        return moduleRoot().resolve(configured).normalize();
    }

    /**
     * 推算模块根目录。推算不出来时退回当前工作目录。
     */
    private static Path moduleRoot() {
        Path codeSource = codeSourcePath();
        if (codeSource != null) {
            if (Files.isDirectory(codeSource)) {
                // 开发期：<module>/target/classes -> <module>/target -> <module>
                Path targetDir = codeSource.getParent();
                if (targetDir != null && targetDir.getParent() != null) {
                    return targetDir.getParent();
                }
            } else {
                // 打包后：以 jar 所在目录为基准
                Path jarDir = codeSource.getParent();
                if (jarDir != null) {
                    return jarDir;
                }
            }
        }
        return Paths.get("").toAbsolutePath().normalize();
    }

    /**
     * 取当前类字节码所在的路径。取不到（或环境限制）时返回 null。
     */
    private static Path codeSourcePath() {
        try {
            var source = UploadPathResolver.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return null;
            }
            // 必须走 toURI()：getLocation() 返回的 URL 里中文是按百分号编码的，
            // 直接取 path 会拿到 %E9%A1%B9%E7%9B%AE 这种字符串，找不到目录。
            URI location = source.getLocation().toURI();
            return Paths.get(location);
        } catch (Exception e) {
            return null;
        }
    }
}
