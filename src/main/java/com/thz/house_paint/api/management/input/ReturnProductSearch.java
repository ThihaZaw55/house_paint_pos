package com.thz.house_paint.api.management.input;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.util.StringUtils;

import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.entity.Sale_;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

public record ReturnProductSearch(String invoice, String customerName, LocalDate paymentDate) {

	public List<Predicate> where(CriteriaBuilder cb, Root<SaleItem> root){
		var params = new ArrayList<Predicate>();
		
		Join<SaleItem, Sale> saleJoin = root.join("sale");
		
		if(this.invoice != null && StringUtils.hasLength(this.invoice)) {
			params.add(cb.equal(saleJoin.get(Sale_.invoice), this.invoice));
		}
		
		if(StringUtils.hasLength(this.customerName)) {
			var supplierName = this.customerName.toLowerCase().concat("%");
			params.add(cb.like(cb.lower(saleJoin.get(Sale_.customerName)), supplierName));
		}
		
		if(this.paymentDate != null) {
			params.add(cb.equal(saleJoin.get(Sale_.saleDate), this.paymentDate));
		}
		
		return params;
	}
}