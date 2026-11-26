package com.thz.house_paint.api.management.output;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VoucherResponse(
        Long paymentId,
        UUID saleId,
        String invoice,
        String customerName,
        String phone,
        LocalDate saleDate,
        LocalDate paymentDate,
        String paymentMethod,
        String status,
        BigDecimal totalAmount,
        BigDecimal amountPaid,
        BigDecimal changeAmount,
        String note,
        List<VoucherItemResponse> items
) {
    public record VoucherItemResponse(
            int productId,
            String itemName,
            String unitName,
            BigDecimal quantity,
            BigDecimal salesPrice,
            BigDecimal discountPrice,
            BigDecimal lineTotal
    ) {}
}