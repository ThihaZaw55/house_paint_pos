package com.thz.house_paint.api.management.output;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.thz.house_paint.model.entity.Item_;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.Product_;
import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.entity.SaleItem_;
import com.thz.house_paint.model.entity.Sale_;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;

public record ReturnProductTableDTO(
	    UUID saleId,
	    String invoice,
	    String customerName,
	    LocalDate returnDate,
	    BigDecimal totalAmount,
	    List<ProductReturnItemDTO> productReturnTableResponse
	) {
	    public static void select(CriteriaBuilder cb, CriteriaQuery<ReturnProductTableDTO> cq, Root<SaleItem> root) {
	        Join<SaleItem, Sale> sale = root.join(SaleItem_.sale);
	        Join<SaleItem, Product> product = root.join(SaleItem_.product);

	        cq.select(cb.construct(
	        		ReturnProductTableDTO.class,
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
