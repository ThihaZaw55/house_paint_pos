package com.thz.house_paint.api.management.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.validator.internal.constraintvalidators.bv.time.futureorpresent.FutureOrPresentValidatorForLocalDate;
import org.springframework.stereotype.Service;
import com.thz.house_paint.api.management.input.PaymentForm;
import com.thz.house_paint.api.management.input.ProductReturnRequest;
import com.thz.house_paint.api.management.input.SaleItemForm;
import com.thz.house_paint.api.management.output.VoucherResponse;
import com.thz.house_paint.model.entity.Payment;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.ProductReturn;
import com.thz.house_paint.model.entity.ProductReturnItem;
import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.repository.ProductRepo;
import com.thz.house_paint.model.repository.ProductReturnRepo;
import com.thz.house_paint.model.repository.SaleRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ext.javatime.deser.LocalDateDeserializer;

@Service
@RequiredArgsConstructor
public class ProductReturnService {

    private final ProductReturnRepo returnProductRepo;
    private final ProductRepo productRepository;
    private final SaleRepo saleRepository;

//    @Transactional
//	public List<ReturnProductTableDTO> search(ReturnProductSearch search){
//	    // purchaseRepo အစား purchaseItemRepo ကို သုံးရပါမည် (PurchaseItem များကို ရှာရန်)
//	    return returnProductRepo.search(cb -> {
//	        var cq = cb.createQuery(SaleItemTableDTO.class);
//	        var root = cq.from(SaleItem.class);
//
//	        SaleItemTableDTO.select(cb, cq, root);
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
    public VoucherResponse saveProductReturn(ProductReturnRequest request) {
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
        
        List<VoucherResponse.VoucherItemResponse> voucherItems = new ArrayList<>();

        // 2. Sale Items များကို ဖြည့်စွက်ပြီး Product Stock များကို နှုတ်ခြင်း
        for (ProductReturnItem itemDto : request.productReturnItems) {
            Product product = productRepository.findById(itemDto.productId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + itemDto.productId()));

            if (product.getStockQuantity() < itemDto.quantity()) {
                throw new RuntimeException("Insufficient stock for product: " + product.getItem());
            }

            product.setStockQuantity(product.getStockQuantity() - itemDto.quantity());
            productRepository.save(product);

            int qty = itemDto.quantity();
            BigDecimal unitSalesPrice = product.getSalePrice();
            BigDecimal discountPrice = BigDecimal.ZERO;
            BigDecimal lineTotal = unitSalesPrice.multiply(BigDecimal.valueOf(qty)).subtract(discountPrice);

            SaleItem saleItem = new SaleItem();
            saleItem.setSale(sale);
            saleItem.setProduct(product);
            saleItem.setQuantity(qty);
            saleItem.setCostPrice(product.getCostPrice());
            saleItem.setSalePrice(unitSalesPrice);
            saleItem.setDiscountPrice(discountPrice);
            saleItem.setSaleDate(effectiveSaleDate);

            sale.getItems().add(saleItem);

            // Voucher item row အတွက် readable name များ ထည့်ပေးခြင်း
            String itemName = product.getItem() != null ? product.getItem().getItemName() : String.valueOf(product.getProductId());
            String unitName = product.getUnit() != null ? product.getUnit().getUnitName() : "";

            voucherItems.add(new VoucherResponse.VoucherItemResponse(
                    product.getProductId(),
                    itemName,
                    unitName,
                    qty,
                    unitSalesPrice,
                    discountPrice,
                    lineTotal
            ));
        }

        Sale savedSale = saleRepository.save(sale);

        // 3. Payment တွင် Sale ကို ချိတ်ဆက်၍ သိမ်းဆည်းခြင်း
        BigDecimal resolvedAmountPaid = request.amount() != null ? request.amount() : request.totalAmount();
        BigDecimal resolvedChangeAmount = request.amount() != null
                ? request.changeAmount()
                : resolvedAmountPaid.subtract(request.totalAmount()).max(BigDecimal.ZERO);

        String resolvedPaymentMethod = (request.paymentMethod() != null && !request.paymentMethod().isBlank())
                ? request.paymentMethod()
                : "CASH";

        Payment.Status resolvedStatus = request.status() != null
                ? Payment.Status.valueOf(request.status())
                : Payment.Status.COMPLETED;

        Payment payment = new Payment();
        payment.setSale(savedSale);
        payment.setAmount(resolvedAmountPaid);
        payment.setPaymentMethod(resolvedPaymentMethod);
        payment.setStatus(resolvedStatus);
        payment.setNote(request.note());
        payment.setPaymentDate(effectivePaymentDate);

        Payment savedPayment = returnProductRepo.save(payment);

        return new VoucherResponse(
                savedPayment.getPaymentId(),
                savedSale.getSaleId(),
                savedSale.getInvoice(),
                savedSale.getCustomerName(),
                request.phone(),
                savedSale.getSaleDate(),
                savedPayment.getPaymentDate(),
                savedPayment.getPaymentMethod(),
                savedPayment.getStatus().name(),
                savedSale.getTotalAmount(),
                savedPayment.getAmount(),
                resolvedChangeAmount,
                savedPayment.getNote(),
                voucherItems
        );
    }

    // 2. READ (GET ALL PAYMENTS)
    public List<Payment> getAllPayments() {
        return returnProductRepo.findAll();
    }

    // 3. READ (GET PAYMENT BY ID)
    public Payment getPaymentById(Long id) {
        return returnProductRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
    }

    // 4. DELETE PAYMENT
    @Transactional
    public void deletePayment(Long id) {
        Payment payment = getPaymentById(id);
        returnProductRepo.delete(payment);
    }

    private String getReturnNumber(String invoice) {
    	String returnNumber;
    	returnNumber = "RTN-"+invoice;
    	return returnNumber;
    }
}