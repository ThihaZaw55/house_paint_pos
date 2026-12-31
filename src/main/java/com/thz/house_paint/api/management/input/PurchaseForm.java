package com.thz.house_paint.api.management.input;

import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.thz.house_paint.model.entity.Purchase;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record PurchaseForm(
		 
		String supplierName,
	    
	    @NotNull(message = "ဝယ်ယူသည့် ရက်စွဲ ပါရပါမည်")
	    LocalDate purchaseDate,
	    
	    @NotEmpty(message = "ဝယ်ယူသည့် ပစ္စည်းစာရင်း အနည်းဆုံး ၁ ခု ပါရပါမည်")
		@JsonProperty("purchaseItems")
	    List<PurchaseItemForm> purchaseItems
	    ) 
{
	public Purchase toEntity(PurchaseForm form) {
		var entity = new Purchase();
		entity.setSupplierName(supplierName);
		entity.setPurchaseDate(purchaseDate);
		return entity;
	}
}
