package com.gtalent.project.controller;

import com.gtalent.project.model.ApiResponse;
import com.gtalent.project.model.Payment;
import com.gtalent.project.model.PaymentDoc;
import com.gtalent.project.model.PaymentDto.*;
import com.gtalent.project.service.EsSearchService;
import com.gtalent.project.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final EsSearchService esSearchService;

    @PostMapping
    public ApiResponse<PaymentResponse> processPayment(@RequestBody ProcessRequest req) {
        return ApiResponse.success(paymentService.processPayment(req));
    }

    @GetMapping
    public ApiResponse<Page<PaymentResponse>> getPayments(Pageable pageable) {
        return ApiResponse.success(paymentService.getPayments(pageable));
    }

    @GetMapping("/receipts/{receiptNo}")
    public ApiResponse<ReceiptPrintResponse> getReceipt(@PathVariable String receiptNo) {
        return ApiResponse.success(paymentService.getReceiptForPrint(receiptNo));
    }

    @GetMapping("/search-transfer")
    public ApiResponse<List<PaymentDoc>> searchTransfer(@RequestParam String lastFive) {
        return ApiResponse.success(esSearchService.searchPaymentsByLastFive(lastFive));
    }
}
