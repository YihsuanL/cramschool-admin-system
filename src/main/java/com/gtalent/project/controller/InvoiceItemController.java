package com.gtalent.project.controller;

import com.gtalent.project.model.ApiResponse;
import com.gtalent.project.model.InvoiceItemDto;
import com.gtalent.project.service.InvoiceItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/invoice-items", "/invoice-items", "/invoice_items"})
@RequiredArgsConstructor
public class InvoiceItemController {

    private final InvoiceItemService invoiceItemService;

    @GetMapping
    public ApiResponse<List<InvoiceItemDto>> getInvoiceItems() {
        return ApiResponse.success(invoiceItemService.getInvoiceItems());
    }
}
