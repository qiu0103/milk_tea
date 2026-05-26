package com.milktea.web;

import com.milktea.service.FileStorageService;
import com.milktea.web.dto.ImageUploadResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/uploads")
@PreAuthorize("hasAnyRole('ADMIN_HQ','ADMIN_BRANCH')")
public class AdminUploadController {

    private final FileStorageService fileStorageService;

    /** 创建 AdminUploadController 实例。 */
    public AdminUploadController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * 批量上传商品图片，表单字段名 files（每张一张，可多 part）。
     */
    @PostMapping("/images")
    public ImageUploadResponse uploadImages(@RequestParam("files") List<MultipartFile> files) {
        /** 处理管理端上传的 ImageUploadResponse 逻辑。 */
        return new ImageUploadResponse(fileStorageService.storeProductImages(files));
    }
}
