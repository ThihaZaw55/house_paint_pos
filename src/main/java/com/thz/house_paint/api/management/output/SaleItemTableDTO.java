package com.thz.house_paint.api.management.output;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.entity.SaleItem_;
import com.thz.house_paint.model.entity.Sale_;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;

public record SaleItemTableDTO(
		UUID saleId,
		String invoice, 
		String customerName, 
		LocalDate saleDate,
		BigDecimal totalAmount, 
		List<SaleItem> items 
	) {
	public static void select(CriteriaBuilder cb, CriteriaQuery<SaleItemTableDTO> cq, Root<SaleItem> root) {
        Join<SaleItem, Sale> sale = root.join("sale");
        var product = root.join("product");
//        var saleID = root.join("saleID");
//        var invoice = sale.join("invoice");
//        var customerName = sale.join("customerName");
//        var saleDate = sale.join("saleDate");

        cq.select(cb.construct(
            SaleItemTableDTO.class,
            sale.get(Sale_.saleId),
            sale.get(Sale_.invoice),
            sale.get(Sale_.customerName),
            sale.get(Sale_.saleDate),
            sale.get(Sale_.totalAmount),
            product.get("product"),
            root.get(SaleItem_.quantity),
            root.get(SaleItem_.costPrice)
        ));
    }
	}
