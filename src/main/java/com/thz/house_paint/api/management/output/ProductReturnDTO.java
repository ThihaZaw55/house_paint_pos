package com.thz.house_paint.api.management.output;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.thz.house_paint.model.entity.Item_;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.ProductReturn;
import com.thz.house_paint.model.entity.ProductReturnItem;
import com.thz.house_paint.model.entity.Product_;
import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.entity.SaleItem_;
import com.thz.house_paint.model.entity.Sale_;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;

public record ProductReturnDTO(
	    String returnNumber,
	    String invoice,
	    String customerName,
	    BigDecimal totalAmount,
	    BigDecimal refundAmount,
	    LocalDate returnDate,
	    List<ProductReturnItemResponse> list
	) {
	
	   record ProductReturnItemResponse(
	    		UUID returnItemId,
	    		int productId,
	    		int returnQuantity,
	    		BigDecimal salePrice,
	    		BigDecimal totalPrice
	    		) {
		   public static ProductReturnItemResponse fromEntity(ProductReturnItem item) {
//			   var product = item.getProduct();
//			   String itemName = (product != null && product.getItem() != null) ? product.getItem().getItemName() : null;
//			   int productID = product != null ? product.getProductId() : null;
			   
			   return new ProductReturnItemResponse(
					   item.getReturnItemId(),
					   item.getProduct().getProductId(),
					   item.getReturnQuantity(),
					   item.getSalePrice(),
					   item.getTotalPrice());
		   }
	    }

	public static ProductReturnDTO toDTO(ProductReturn entity) {
		if(entity == null) return null;
		
		List<ProductReturnItemResponse> mappItems = entity.getReturnItems()== null ? List.of() 
				: entity.getReturnItems().stream().map(ProductReturnItemResponse::fromEntity).toList();
		LocalDate date = entity.getReturnDate() != null ? entity.getReturnDate() : null;
		
		var dto = new ProductReturnDTO(
				entity.getReturnNumber(), 
				entity.getInvoice(), 
				entity.getCustomerName(),
				entity.getTotalAmount(), 
				entity.getRefundAmount(), 
				date,
				mappItems);
		
		return dto;
	}
	    public static void select(CriteriaBuilder cb, CriteriaQuery<ProductReturnDTO> cq, Root<SaleItem> root) {
	        Join<SaleItem, Sale> sale = root.join(SaleItem_.sale);
	        Join<SaleItem, Product> product = root.join(SaleItem_.product);

	        cq.select(cb.construct(
	        		ProductReturnDTO.class,
	            root.get(SaleItem_.saleItemId),
	            sale.get(Sale_.invoice),
	            sale.get(Sale_.customerName),
	            sale.get(Sale_.saleDate),
	            sale.get(Sale_.totalAmount),
	            product.get(Product_.item).get(Item_.itemName), // Item entity ထဲက String field နာမည်အတိုင်း ညှိပါ
	            root.get(SaleItem_.quantity),
	            root.get(SaleItem_.salePrice)
	        ));
	    }

	}

