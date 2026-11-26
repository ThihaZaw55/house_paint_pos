package com.thz.house_paint.api.management.input;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PaymentForm(
		String invoice, 
		LocalDate paymentDate,
		LocalDate saleDate, 
		String customerName,
		String phone,
		BigDecimal totalAmount,
		BigDecimal amount,
		BigDecimal changeAmount,
		String paymentMethod,
		String status,
		String note,
		
		List<SaleItemForm> items) {

}
