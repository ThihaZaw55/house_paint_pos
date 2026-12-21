package com.thz.house_paint.api.management.input;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.util.StringUtils;

import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.ProductReturnItem;
import com.thz.house_paint.model.entity.Product_;
import com.thz.house_paint.model.entity.Purchase;
import com.thz.house_paint.model.entity.PurchaseItem;
import com.thz.house_paint.model.entity.Purchase_;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

public record ProductSearch(String key) {

//	public List<Predicate> where(CriteriaBuilder cb, Root<Productt> root){
//		var params = new ArrayList<Predicate>();
//		
//		Join<ProductReturnItem, Product> purchaseJoin = root.join("product");
//		
//	
//		
//		if(StringUtils.hasLength(this.key)) {
//			var key = this.key.toLowerCase().concat("%");
//			params.add(cb.like(cb.lower(purchaseJoin.get(Product_.item)), key));
//		}
//		
//		return params;
//	}
}