package com.thz.house_paint.api.management.input;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.thz.house_paint.model.entity.ProductReturn;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ProductReturnRequest(
		@NotNull(message = "invoice ပါရပါမည်")
	    String invoice,
	    @NotNull(message = "customer ပါရပါမည်")
	    String customerName,
	    @NotNull(message = "ဝယ်ယူသည့် ရက်စွဲ ပါရပါမည်")
	    LocalDate purchaseDate,
	    @NotNull(message = "Total not null")
	    BigDecimal totalCost,
	    @NotNull(message = "Total not null")
	    BigDecimal refundAmount,
	    
	    @NotEmpty(message = "Return ပစ္စည်းစာရင်း အနည်းဆုံး ၁ ခု ပါရပါမည်")
		@Valid
	    List<ProductReturnItemRequest> productReturnItems
	    ) 
{
	public ProductReturn toEntity(ProductReturnRequest form) {
		var entity = new ProductReturn();
		entity.setInvoice(invoice);
		entity.setCustomerName(customerName);
		entity.setTotalAmount(totalCost);
		entity.setRefundAmount(refundAmount);
		return entity;
	}
}
