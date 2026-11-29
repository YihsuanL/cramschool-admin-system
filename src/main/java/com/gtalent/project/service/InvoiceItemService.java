package com.gtalent.project.service;

import com.gtalent.project.model.InvoiceItem;
import com.gtalent.project.model.InvoiceItemDto;
import com.gtalent.project.repository.InvoiceItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InvoiceItemService {

    private final InvoiceItemRepository invoiceItemRepository;

    @Transactional(readOnly = true)
    public List<InvoiceItemDto> getInvoiceItems() {
        return invoiceItemRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private InvoiceItemDto toResponse(InvoiceItem item) {
        return new InvoiceItemDto(
                item.getId(),
                item.getInvoice().getId(),
                item.getInvoice().getInvoiceNo(),
                item.getCourseId(),
                item.getItemCategory(),
                item.getTitle(),
                item.getUnitPrice(),
                item.getDiscountAmount(),
                item.getActualAmount(),
                item.getIsCustomPrice(),
                item.getCustomNote()
        );
    }
}
