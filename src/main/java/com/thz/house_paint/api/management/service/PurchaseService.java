package com.thz.house_paint.api.management.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.thz.house_paint.api.management.input.PurchaseForm;
import com.thz.house_paint.api.management.input.PurchaseItemForm;
import com.thz.house_paint.api.management.input.PurchaseSearch;
import com.thz.house_paint.api.management.output.PurchaseDTO;
import com.thz.house_paint.api.management.output.PurchaseItemTableDTO;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.Purchase;
import com.thz.house_paint.model.entity.PurchaseItem;
import com.thz.house_paint.model.repository.ProductRepo;
import com.thz.house_paint.model.repository.PurchaseItemRepo;
import com.thz.house_paint.model.repository.PurchaseRepo;
import com.thz.house_paint.utils.exceptions.custom.ResourceNotFoundException;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PurchaseService {
	
	private final ProductRepo productRepo;
	private final PurchaseRepo purchaseRepo;
	private final PurchaseItemRepo purchaseItemRepo;
	
	@Transactional(readOnly = true)
	public List<PurchaseItemTableDTO> search(PurchaseSearch search){
	    // purchaseRepo အစား purchaseItemRepo ကို သုံးရပါမည် (PurchaseItem များကို ရှာရန်)
	    return purchaseItemRepo.search(cb -> {
	        var cq = cb.createQuery(PurchaseItemTableDTO.class);
	        var root = cq.from(PurchaseItem.class);

	        PurchaseItemTableDTO.select(cb, cq, root);

	        var predicates = search.where(cb, root);
	        if (!predicates.isEmpty()) {
	            cq.where(predicates.toArray(Predicate[]::new));
	        }
	        
	        return cq;
	    });
	}
	
	@Transactional
	public PurchaseDTO createPurchase(PurchaseForm form) {
        Purchase purchase = new Purchase();
        purchase.setSupplierName(form.supplierName());
        purchase.setPurchaseDate(form.purchaseDate());
        purchase.setPurchaseUpdateDate(form.purchaseDate());

        BigDecimal calculatedTotal = BigDecimal.ZERO;

        for (PurchaseItemForm itemForm : form.purchaseItems()) {
            Product product = productRepo.findById(itemForm.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found id: " + itemForm.productId()));

            PurchaseItem item = new PurchaseItem();
            item.setProduct(product);
            item.setBuyQuantity(itemForm.buyQuantity());
            item.setCostPrice(itemForm.costPrice());
            item.setSalePrice(itemForm.salePrice());

            updateProductStockAndCost(
                    product, 
                    itemForm.buyQuantity(), 
                    itemForm.costPrice(), 
                    itemForm.salePrice(),
                    true
            );

            BigDecimal subTotal = itemForm.costPrice().multiply(BigDecimal.valueOf(itemForm.buyQuantity()));
            calculatedTotal = calculatedTotal.add(subTotal);

            purchase.addPurchaseItem(item); 
        }

        purchase.setTotalAmount(calculatedTotal);

        // CascadeType.ALL ကြောင့် Purchase ကို save လုပ်သည်နှင့် PurchaseItem များပါ DB ထဲ အလိုအလျောက် ဝင်သွားပါမည်
        Purchase savedPurchase = purchaseRepo.save(purchase);
        
        return PurchaseDTO.toDTO(savedPurchase);
    }
	
	// 2. READ BY ID
    @Transactional(readOnly = true)
    public PurchaseDTO getPurchaseById(UUID id) {
        return purchaseRepo.findById(id)
                .map(PurchaseDTO::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<PurchaseDTO> getAllPurchases() {
        return purchaseRepo.findAll().stream()
                .map(PurchaseDTO::toDTO)
                .toList();
    }

	@Transactional
public PurchaseDTO updatePurchase(UUID id, PurchaseUpdateForm form) {
    if (form == null) return null;

    Purchase existingPurchase = purchaseRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Invalid Purchase ID: " + id));

    existingPurchase.setSupplierName(form.supplierName());
    if (form.purchaseDate() != null) {
        existingPurchase.setPurchaseUpdateDate(form.purchaseDate());
    }

    Map<UUID, PurchaseItem> existingById = existingPurchase.getItems().stream()
            .filter(item -> item.getPurchaseItemId() != null)
            .collect(Collectors.toMap(PurchaseItem::getPurchaseItemId, Function.identity()));

    BigDecimal recalculatedTotal = BigDecimal.ZERO;

    for (PurchaseItemForm itemForm : form.items()) {
        PurchaseItem target = existingById.get(itemForm.purchaseItemId());
        if (target == null) {
            continue; // သို့မဟုတ် item အသစ်ထည့်ခွင့်ရှိရင် new PurchaseItem() ဆောက်ပြီး add လုပ်ပါ
        }

        int oldQty = target.getQuantity();
        int newQty = itemForm.quantity();
        BigDecimal newCostPrice = itemForm.costPrice();

        // 1. PurchaseItem fields update
        target.setCostPrice(newCostPrice);
        target.setQuantity(newQty);
        if (itemForm.salePrice() != null) {
            target.setSalePrice(itemForm.salePrice());
        }

        // 2. Quantity ပြောင်းသွားရင် Product stock ကို difference နဲ့သာ ညှိပါ
        int qtyDiff = newQty - oldQty;
        if (qtyDiff != 0 && target.getProduct() != null) {
            Product product = target.getProduct();
            int updatedStock = product.getStockQuantity() + qtyDiff;
            if (updatedStock < 0) {
                throw new IllegalStateException("Insufficient stock for product: " + product.getProductId());
            }
            product.setStockQuantity(updatedStock);
        }

        recalculatedTotal = recalculatedTotal.add(
                newCostPrice.multiply(BigDecimal.valueOf(newQty))
        );
    }

    existingPurchase.setTotalCost(recalculatedTotal); // entity field နာမည်အတိုင်း setTotalAmount/setTotalCost သုံးပါ
    Purchase updatedPurchase = purchaseRepo.save(existingPurchase);
    return PurchaseDTO.toDTO(updatedPurchase);
}
	
    // --- Helper Methods ---
    private void updateProductStockAndCost(Product product, int buyQty, BigDecimal newCost, BigDecimal newSalesPrice, boolean isOwn) {
        int oldStock = product.getStockQuantity();
        BigDecimal oldCost = product.getCostPrice();
        BigDecimal totalOldVal = BigDecimal.ZERO;
        BigDecimal totalNewVal = BigDecimal.ZERO;
        BigDecimal weightedCost = BigDecimal.ZERO;
        
        int updatedStock = oldStock + buyQty;
        product.setStockQuantity(updatedStock);
        if(isOwn) {
            product.setCostPrice(newCost);
            product.setSalePrice(newSalesPrice);
        } else {
        	 // Weighted Average Cost Formula: ((OldStock * OldCost) + (BuyQty * NewCost)) / NewStock
            totalOldVal = oldCost.multiply(BigDecimal.valueOf(oldStock));
            totalNewVal = newCost.multiply(BigDecimal.valueOf(buyQty));
            weightedCost = totalOldVal.add(totalNewVal).divide(BigDecimal.valueOf(updatedStock), 2, RoundingMode.HALF_UP);
            
            product.setCostPrice(weightedCost);
            product.setSalePrice(newSalesPrice); // ရောင်းစျေးအသစ်အတိုင်း Update ပြုလုပ်ခြင်း
        }
        productRepo.save(product);
    }

    @Transactional
    public void deletePurchase(UUID id) {
        if(!purchaseRepo.existsById(id)) {
            throw new ResourceNotFoundException("Cannot delete. Purchase not found with ID: " + id);
        }

		purchaseItemRepo.deleteById(id);
        purchaseRepo.deleteById(id);
    }
}
