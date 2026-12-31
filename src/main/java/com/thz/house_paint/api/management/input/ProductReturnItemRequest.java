package com.thz.house_paint.api.management.input;

import java.math.BigDecimal;
import com.thz.house_paint.model.entity.Colour;
import com.thz.house_paint.model.entity.Item;
import com.thz.house_paint.model.entity.ProductReturnItem;
import com.thz.house_paint.model.entity.Unit;
import jakarta.validation.constraints.NotNull;

public record ProductReturnItemRequest(
		@NotNull(message = "Item ID မဖြစ်မနေ ပါရပါမည်")
		Integer productId,
		@NotNull(message = "Return quantity မဖြစ်မနေ ပါရပါမည်")
        Integer returnQuantity,
		@NotNull(message = "cost price is greater than 0")
		BigDecimal costPrice,
		@NotNull(message = "sale price is greater than 0")
		BigDecimal salePrice
) {
	public ProductReturnItem toEntity(Item item, Unit unit, Colour colour, String imageUrl) {
		        ProductReturnItem productReturnItem = new ProductReturnItem();
		        productReturnItem.setReturnQuantity(this.returnQuantity);
		        productReturnItem.setSalePrice(this.costPrice());
		        productReturnItem.setSalePrice(this.salePrice());
		        return productReturnItem;
	}
}
