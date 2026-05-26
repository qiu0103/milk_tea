package com.milktea.service;

import com.milktea.config.UploadProperties;
import com.milktea.web.error.ApiException;
import jakarta.annotation.PostConstruct;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {

    private final UploadProperties properties;
    private Path rootDir;

    /** 创建 FileStorageService 实例。 */
    public FileStorageService(UploadProperties properties) {
        this.properties = properties;
    }

    /** 初始化文件storage。 */
    @PostConstruct
    void init() throws IOException {
        rootDir = Paths.get(properties.getDir()).toAbsolutePath().normalize();
        Files.createDirectories(rootDir);
    }

    /**
     * 保存多张商品图片，返回可公开访问的相对路径（如 /uploads/uuid.jpg）。
     */
    public List<String> storeProductImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw ApiException.badRequest("请选择至少一张图片");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            urls.add(storeOne(file));
        }
        if (urls.isEmpty()) {
            throw ApiException.badRequest("请选择至少一张图片");
        }
        return urls;
    }

    /** 处理文件storage的 storeOne 逻辑。 */
    private String storeOne(MultipartFile file) {
        /** 解析extension。 */
        String ext = resolveExtension(file);
        if (ext == null) {
            throw ApiException.badRequest("仅支持 JPEG、PNG、GIF、WebP 图片");
        }
        String filename = UUID.randomUUID() + ext;
        Path dest = rootDir.resolve(filename);
        try {
            file.transferTo(dest.toFile());
        } catch (IOException e) {
            throw ApiException.badRequest("文件保存失败");
        }
        return "/uploads/" + filename;
    }

    /** 解析extension。 */
    private String resolveExtension(MultipartFile file) {
        String ct = file.getContentType();
        if (ct != null) {
            String lower = ct.toLowerCase(Locale.ROOT);
            if (lower.equals(MediaType.IMAGE_JPEG_VALUE) || lower.equals("image/jpg")) {
                return ".jpg";
            }
            if (lower.equals(MediaType.IMAGE_PNG_VALUE)) {
                return ".png";
            }
            if (lower.equals(MediaType.IMAGE_GIF_VALUE)) {
                return ".gif";
            }
            if (lower.equals("image/webp")) {
                return ".webp";
            }
        }
        /** 处理文件storage的 extensionFromFilename 逻辑。 */
        String fromName = extensionFromFilename(file.getOriginalFilename());
        if (fromName.equals(".jpeg")) {
            return ".jpg";
        }
        if (isAllowedExtension(fromName)) {
            return fromName;
        }
        return null;
    }

    /** 处理文件storage的 extensionFromFilename 逻辑。 */
    private static String extensionFromFilename(String name) {
        if (name == null) {
            return "";
        }
        int i = name.lastIndexOf('.');
        if (i < 0) {
            return "";
        }
        return name.substring(i).toLowerCase(Locale.ROOT);
    }

    /** 判断是否allowedextension。 */
    private static boolean isAllowedExtension(String ext) {
        return ext.equals(".jpg") || ext.equals(".jpeg") || ext.equals(".png")
                || ext.equals(".gif") || ext.equals(".webp");
    }
}
