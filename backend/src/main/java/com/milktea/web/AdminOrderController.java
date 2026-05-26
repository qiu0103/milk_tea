package com.milktea.web;

import com.milktea.security.AuthUser;
import com.milktea.service.OrderImportJobRegistry;
import com.milktea.service.OrderImportProgressCallback;
import com.milktea.service.OrderService;
import com.milktea.web.dto.OrderDetailDto;
import com.milktea.web.dto.OrderImportJobAcceptedDto;
import com.milktea.web.dto.OrderImportJobStatusDto;
import com.milktea.web.dto.OrderImportResultDto;
import com.milktea.web.dto.PageResponse;
import com.milktea.web.error.ApiException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Semaphore;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminOrderController {

    /**
     * 单机部署下禁止并发订单导入；多实例需改为分布式锁或异步任务方案。
     * 使用 Semaphore：许可在请求线程 acquire，在导入线程 release（ReentrantLock 必须同一线程 unlock）。
     */
    private static final Semaphore ORDER_IMPORT_SLOT = new Semaphore(1);

    private final OrderService orderService;
    private final OrderImportJobRegistry orderImportJobRegistry;
    private final Executor orderImportExecutor;

    /** 创建 AdminOrderController 实例。 */
    public AdminOrderController(
            OrderService orderService,
            OrderImportJobRegistry orderImportJobRegistry,
            @Qualifier("orderImportExecutor") Executor orderImportExecutor
    ) {
        this.orderService = orderService;
        this.orderImportJobRegistry = orderImportJobRegistry;
        this.orderImportExecutor = orderImportExecutor;
    }

    /** 查询管理端订单列表。 */
    @GetMapping
    public PageResponse<OrderDetailDto> list(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.listForAdminHq(user, branchId, page, size);
    }

    @GetMapping(
            value = "/import/template",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
    /** 导入template。 */
    public void importTemplate(HttpServletResponse response) throws IOException {
        response.setHeader("Content-Disposition", "attachment; filename=\"order-import-template.xlsx\"");
        response.getOutputStream().write(orderService.buildImportTemplateXlsx());
    }

    /** 获取导入任务。 */
    @GetMapping("/import/jobs/{jobId}")
    public OrderImportJobStatusDto getImportJob(@PathVariable String jobId) {
        return orderImportJobRegistry.get(jobId)
                .orElseThrow(() -> ApiException.notFound("导入任务不存在"));
    }

    /** 处理管理端订单的 get 逻辑。 */
    @GetMapping("/{id}")
    public OrderDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getOrder(user, id);
    }

    /** 导入spreadsheet。 */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OrderImportJobAcceptedDto> importSpreadsheet(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("请选择导入文件");
        }
        if (!ORDER_IMPORT_SLOT.tryAcquire()) {
            throw ApiException.conflict("已有订单导入任务进行中，请稍后再试");
        }
        try {
            byte[] bytes = file.getBytes();
            String originalFilename = file.getOriginalFilename();
            String jobId = orderImportJobRegistry.createJob();
            orderImportExecutor.execute(() -> {
                try {
                    /** 处理管理端订单的 OrderImportProgressCallback 逻辑。 */
                    OrderImportProgressCallback progress = new OrderImportProgressCallback() {
                        /** 处理totalsknown。 */
                        @Override
                        public void onTotalsKnown(int totalOrderGroups) {
                            orderImportJobRegistry.setTotals(jobId, totalOrderGroups);
                        }

                        /** 处理进度。 */
                        @Override
                        public void onProgress(int processedOrderGroups, int totalOrderGroups) {
                            orderImportJobRegistry.setProgress(jobId, processedOrderGroups, totalOrderGroups);
                        }
                    };
                    OrderImportResultDto result = orderService.importOrdersFromSpreadsheetForAdmin(
                            /** 处理管理端订单的 ByteArrayInputStream 逻辑。 */
                            new ByteArrayInputStream(bytes),
                            originalFilename,
                            progress
                    );
                    orderImportJobRegistry.complete(jobId, result);
                } catch (Throwable t) {
                    orderImportJobRegistry.fail(jobId, t);
                } finally {
                    ORDER_IMPORT_SLOT.release();
                }
            });
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new OrderImportJobAcceptedDto(jobId));
        } catch (IOException e) {
            ORDER_IMPORT_SLOT.release();
            throw ApiException.badRequest("读取上传文件失败");
        } catch (RuntimeException e) {
            ORDER_IMPORT_SLOT.release();
            throw e;
        }
    }

}
