package com.thz.house_paint.api.management.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import com.thz.house_paint.api.management.input.ProductReturnItemRequest;
import com.thz.house_paint.api.management.input.ProductReturnRequest;
import com.thz.house_paint.api.management.output.ProductReturnDTO;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.ProductReturn;
import com.thz.house_paint.model.entity.ProductReturnItem;
import com.thz.house_paint.model.repository.ProductRepo;
import com.thz.house_paint.model.repository.ProductReturnRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductReturnService {


	private final ProductReturnRepo productReturnRepo;
    //private final ProductReturnItemRepo productReturnItemRepo;
    private final ProductRepo productRepo;

//	ProductReturnService(ProductReturnDTO productReturnDTO) {
//		this.productReturnDTO = productReturnDTO;
//	}
    

//    @Transactional
//	public List<ReturnProductTableDTO> search(ReturnProductSearch search){
//	    // purchaseRepo အစား purchaseItemRepo ကို သုံးရပါမည် (PurchaseItem များကို ရှာရန်)
//	    return returnProductRepo.search(cb -> {
//	        var cq = cb.createQuery(productReturnItemTableDTO.class);
//	        var root = cq.from(productReturnItem.class);
//
//	        productReturnItemTableDTO.select(cb, cq, root);
//
//	        var predicates = search.where(cb, root);
//	        if (!predicates.isEmpty()) {
//	            cq.where(predicates.toArray(Predicate[]::new));
//	        }
//	        
//	        return cq;
//	    });
//	}
//    
//    @Transactional
//    public ProductReturnDTO confirmReturn(ProductReturnForm request) {
//        if (request.getItems() == null || request.getItems().isEmpty()) {
//            throw new IllegalArgumentException("At least one return item is required.");
//        }
//
//        ProductReturn productReturn = new ProductReturn();
//        productReturn.setReturnNumber(generateReturnNumber());
//        productReturn.setInvoice(request.getInvoice());
//        productReturn.setCustomerName(request.getCustomerName());
//        productReturn.setReason(request.getReason());
//        productReturn.setReturnDate(LocalDateTime.now());
//
//        BigDecimal totalRefund = BigDecimal.ZERO;
//        boolean hasReturnedItem = false;
//
//        for (ReturnItemRequestDTO itemReq : request.getItems()) {
//            int qty = itemReq.getReturnQty();
//            if (qty <= 0) {
//                continue;
//            }
//            hasReturnedItem = true;
//
//            // 1. ဝယ်ထားသည့် အရေအတွက်ထက် ကျော်လွန်ခြင်း ရှိမရှိ စစ်ဆေးခြင်း
//            validateReturnableQuantity(request.getInvoice(), itemReq.getProductId(), qty);
//
//            Product product = productRepo.findById(itemReq.getProductId())
//                    .orElseThrow(() -> new EntityNotFoundException("Product not found: " + itemReq.getProductId()));
//
//            // 2. BigDecimal ဖြင့် တစ်ခုချင်းစီနှင့် စုစုပေါင်းတန်ဖိုး တွက်ချက်ခြင်း
//            BigDecimal unitPrice = itemReq.getUnitPrice();
//            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
//            totalRefund = totalRefund.add(lineTotal);
//
//            // 3. Return reason ပေါ်မူတည်၍ Stock ပြင်ဆင်ခြင်း
//            applyStockAdjustment(product, qty, request.getReason());
//
//            // 4. Child item entity တည်ဆောက်ခြင်း
//            ProductReturnItem returnItem = new ProductReturnItem();
//            returnItem.setProduct(product);
//            returnItem.setReturnQuantity(qty);
//            returnItem.setSalePrice(unitPrice);
//            returnItem.setTotalPrice(lineTotal);
//
//            productReturn.addReturnItem(returnItem);
//        }
//
//        if (!hasReturnedItem) {
//            throw new IllegalArgumentException("Return quantity must be greater than zero.");
//        }
//
//        productReturn.setTotalAmount(totalRefund);
//        productReturn.setRefundAmount(totalRefund);
//
//        // 5. Return နှင့် item များကို သိမ်းဆည်းပြီး ငွေစာရင်း/Payment ကို ချိန်ညှိခြင်း
//        ProductReturn savedReturn = productReturnRepo.save(productReturn);
//        recordRefundOrLedgerEntry(savedReturn);
//
//        return savedReturn;
//    }

//    private void applyStockAdjustment(Product product, int qty, String reason) {
//        boolean isDamaged = reason != null && reason.toLowerCase().contains("damaged");
//        if (!isDamaged) {
//            // ပစ္စည်းအကောင်းဆိုလျှင် ရောင်းနိုင်သော stock ထဲ ပြန်ပေါင်းထည့်ပါ
//            // product.setStockQuantity(product.getStockQuantity() + qty);
//            //productRepo.save(product);
//        }
//        // Damaged ဖြစ်ပါက sellable stock ထဲ မပေါင်းဘဲ ProductLog တွင် မှတ်တမ်းတင်ပါ
//    }

    @Transactional
    public ProductReturnDTO saveProductReturn(ProductReturnRequest request) {
        LocalDate effectiveReturnDate =  LocalDate.now();
       // LocalDate effectivePaymentDate = LocalDate.now();
        String returnNumber = getReturnNumber(request.invoice());
        // 1. Sale Header တည်ဆောက်ခြင်း
        ProductReturn productReturn = new ProductReturn();
        productReturn.setInvoice(request.invoice());
        productReturn.setReturnNumber(returnNumber);
        productReturn.setCustomerName(request.customerName());
        productReturn.setRefundAmount(request.refundAmount());
        productReturn.setReturnDate(effectiveReturnDate);
        	
        // 2. Sale Items များကို ဖြည့်စွက်ပြီး Product Stock များကို နှုတ်ခြင်း
        for (ProductReturnItemRequest itemDto : request.returnProducts()) {
            Product product = productRepo.findById(itemDto.productId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + itemDto.productId()));

            if (product.getStockQuantity() < itemDto.returnQuantity()) {
                throw new RuntimeException("Insufficient stock for product: " + product.getItem());
            }

            int qty = itemDto.returnQuantity();
            BigDecimal salesPrice = itemDto.salePrice();

            ProductReturnItem productReturnItem = new ProductReturnItem();
            productReturnItem.setProduct(product);
            productReturnItem.setReturnQuantity(qty);
            productReturnItem.setSalePrice(salesPrice);
            productReturnItem.setTotalPrice(totalAmount(qty, salesPrice));
            
            productReturn.addReturnProduct(productReturnItem);
           // productReturnItems.add(productReturnItem);

            product.setStockQuantity(product.getStockQuantity() + qty);
            productRepo.save(product);

        }
        ProductReturn entity = productReturnRepo.save(productReturn);

        return ProductReturnDTO.toDTO(entity);

    }

//    // 2. READ (GET ALL PAYMENTS)
    public List<ProductReturnDTO> getAllReturn() {
    	List<ProductReturnDTO> list = new ArrayList<ProductReturnDTO>();
		try {
			list = productReturnRepo.findAll()
					.stream()
					.map(ProductReturnDTO::toDTO)
					.collect(Collectors.toList());
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        return  list;
    }

//    // 3. READ (GET PAYMENT BY ID)
//    public ProductReturnDTO getPaymentById(Long id) {
//        return returnProductRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
//    }

    // 4. DELETE PAYMENT
    @Transactional
    public void deletePayment(Long id) {
//    	ProductReturn payment = getProductReturnById(id);
//        return ProductReturnRepo.delete(payment);
    }

    private String getReturnNumber(String invoice) {
    	String returnNumber;
    	returnNumber = "RTN-"+invoice;
    	return returnNumber;
    }
    
    private BigDecimal totalAmount(int qty, BigDecimal salePrice) {
    	if(salePrice == null || qty <= 0) {
    		return BigDecimal.ZERO;
    	}
    	
    	return salePrice.multiply(BigDecimal.valueOf(qty));
    }

	public ProductReturnDTO getProductReturnByID(Long id) {
		// TODO Auto-generated method stub
		return null;
	}
}