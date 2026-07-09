package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@ConfigurationProperties(prefix = "milktea.upload")
public class UploadProperties {

    /**
     * 上传文件存储目录。可通过环境变量 {@code MILKTEA_UPLOAD_DIR} 指定绝对路径；
     * 未配置时自动定位仓库根目录下的 {@code data/uploads}（兼容 IDEA 项目根与 {@code cd backend} 启动）。
     */
    private String dir = "";

    private volatile Path resolvedDir;

    public String getDir() {
        return resolvedDir().toString();
    }

    public void setDir(String dir) {
        this.dir = dir != null ? dir : "";
        this.resolvedDir = null;
    }

    Path resolvedDir() {
        Path cached = resolvedDir;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (resolvedDir == null) {
                resolvedDir = resolveUploadDir(Paths.get("").toAbsolutePath().normalize(), dir);
            }
            return resolvedDir;
        }
    }

    static Path resolveUploadDir(Path cwd, String configured) {
        String env = System.getenv("MILKTEA_UPLOAD_DIR");
        if (env != null && !env.isBlank()) {
            return Paths.get(env.trim()).toAbsolutePath().normalize();
        }

        Path repoRoot = findRepoRoot(cwd);
        List<Path> candidates = new ArrayList<>();
        if (repoRoot != null) {
            candidates.add(repoRoot.resolve("data/uploads"));
        }
        candidates.add(cwd.resolve("data/uploads").normalize());
        candidates.add(cwd.resolve("../data/uploads").normalize());
        if (configured != null && !configured.isBlank()) {
            candidates.add(Paths.get(configured.trim()).toAbsolutePath().normalize());
        }

        Set<Path> unique = new LinkedHashSet<>(candidates);
        Path firstExisting = null;
        for (Path candidate : unique) {
            if (!Files.isDirectory(candidate)) {
                continue;
            }
            if (firstExisting == null) {
                firstExisting = candidate;
            }
            if (directoryHasFiles(candidate)) {
                return candidate;
            }
        }
        if (firstExisting != null) {
            return firstExisting;
        }
        if (repoRoot != null) {
            return repoRoot.resolve("data/uploads");
        }
        if (cwd.getFileName() != null && "backend".equals(cwd.getFileName().toString())) {
            return cwd.resolve("../data/uploads").normalize();
        }
        return cwd.resolve("data/uploads");
    }

    private static boolean directoryHasFiles(Path dir) {
        try (var stream = Files.list(dir)) {
            return stream.anyMatch(Files::isRegularFile);
        } catch (IOException e) {
            return false;
        }
    }

    /** 向上查找同时包含 backend、customer-app 的仓库根。 */
    static Path findRepoRoot(Path start) {
        Path p = start;
        for (int i = 0; i < 6 && p != null; i++) {
            if (Files.isDirectory(p.resolve("backend"))
                    && Files.isDirectory(p.resolve("customer-app"))) {
                return p;
            }
            p = p.getParent();
        }
        return null;
    }
}
