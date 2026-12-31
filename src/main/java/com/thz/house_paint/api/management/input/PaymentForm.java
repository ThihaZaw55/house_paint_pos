package com.thz.house_paint.api.management.input;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotNull;


public record PaymentForm(
		String invoice, 
		LocalDate paymentDate,
		LocalDate saleDate, 
		String customerName,
		String phone,
		@NotNull(message = "sale price is greater than 0")
		BigDecimal receivedAmount,
		BigDecimal discountAmount,
		BigDecimal changeAmount,
		String paymentMethod,
		String status,
		String note,
		List<SaleItemForm> items) {

}
