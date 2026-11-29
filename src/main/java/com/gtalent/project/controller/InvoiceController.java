package com.gtalent.project.controller;

import com.gtalent.project.model.ApiResponse;
import com.gtalent.project.model.InvoiceDto.*;
import com.gtalent.project.service.InvoiceService;
import com.gtalent.project.service.PromotionEngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/invoices", "/invoices"})
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final PromotionEngineService promotionEngineService;

    @PostMapping("/calculate-preview")
    public ApiResponse<PreviewResponse> preview(@RequestBody PreviewRequest req) {
        return ApiResponse.success(promotionEngineService.calculateBilling(req.studentId(), req.courseIds(), req.bookCourseIds(), req.manualItems()));
    }

    @PostMapping
    public ApiResponse<InvoiceResponse> createInvoice(@RequestBody CreateRequest req) {
        return ApiResponse.success(invoiceService.createInvoice(req));
    }

    @PostMapping("/replace-reissue")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<InvoiceResponse> replaceAndReissue(@RequestBody ReplaceRequest req) {
        return ApiResponse.success(invoiceService.replaceAndReissueInvoice(req));
    }

    @GetMapping
    public ApiResponse<Page<InvoiceResponse>> getInvoices(Pageable pageable) {
        return ApiResponse.success(invoiceService.getInvoices(pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<InvoiceResponse> getInvoice(@PathVariable Long id) {
        return ApiResponse.success(invoiceService.getInvoice(id));
    }
}
