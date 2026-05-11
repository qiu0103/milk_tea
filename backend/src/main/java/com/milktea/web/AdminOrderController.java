package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.OrderService;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.OrderImportResultDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.error.ApiException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.locks.ReentrantLock;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    /** 单机部署下禁止并发订单导入；多实例需改为分布式锁或异步任务方案 */
    private static final ReentrantLock ORDER_IMPORT_LOCK = new ReentrantLock();

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public PageResponse<OrderDetailDto> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.listAllForAdmin(page, size);
    }

    @GetMapping(
            value = "/import/template",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    public void importTemplate(HttpServletResponse response) throws IOException {
        response.setHeader("Content-Disposition", "attachment; filename=\"order-import-template.xlsx\"");
        response.getOutputStream().write(orderService.buildImportTemplateXlsx());
    }

    @GetMapping("/{id}")
    public OrderDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OrderImportResultDto importSpreadsheet(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("请选择导入文件");
        }
        if (!ORDER_IMPORT_LOCK.tryLock()) {
            throw ApiException.conflict("已有订单导入任务进行中，请稍后再试");
        }
        try {
            return orderService.importOrdersFromSpreadsheetForAdmin(file.getInputStream(), file.getOriginalFilename());
        } catch (IOException e) {
            throw ApiException.badRequest("读取上传文件失败");
        } finally {
            ORDER_IMPORT_LOCK.unlock();
        }
    }

}
