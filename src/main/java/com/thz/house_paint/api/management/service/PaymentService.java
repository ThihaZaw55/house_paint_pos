package com.thz.house_paint.api.management.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.thz.house_paint.api.management.input.PaymentForm;
import com.thz.house_paint.api.management.input.PaymentSearch;
import com.thz.house_paint.api.management.input.SaleItemForm;
import com.thz.house_paint.api.management.output.SaleItemTableDTO;
import com.thz.house_paint.api.management.output.VoucherResponse;
import com.thz.house_paint.model.entity.Payment;
import com.thz.house_paint.model.entity.Product;
import com.thz.house_paint.model.entity.Sale;
import com.thz.house_paint.model.entity.SaleItem;
import com.thz.house_paint.model.repository.PaymentRepo;
import com.thz.house_paint.model.repository.ProductRepo;
import com.thz.house_paint.model.repository.SaleRepo;

import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepo paymentRepo;
    private final ProductRepo productRepository;
    private final SaleRepo saleRepository;

    @Transactional
	public List<SaleItemTableDTO> search(PaymentSearch search){
	    // purchaseRepo အစား purchaseItemRepo ကို သုံးရပါမည် (PurchaseItem များကို ရှာရန်)
	    return paymentRepo.search(cb -> {
	        var cq = cb.createQuery(SaleItemTableDTO.class);
	        var root = cq.from(SaleItem.class);

	        SaleItemTableDTO.select(cb, cq, root);

	        var predicates = search.where(cb, root);
	        if (!predicates.isEmpty()) {
	            cq.where(predicates.toArray(Predicate[]::new));
	        }
	        
	        return cq;
	    });
	}
    
    @Transactional
public VoucherResponse savePayment(PaymentForm request) {
    LocalDate effectiveSaleDate = request.saleDate() != null ? request.saleDate() : LocalDate.now();
    LocalDate effectivePaymentDate = request.paymentDate() != null ? request.paymentDate() : LocalDate.now();

    Sale sale = new Sale();
    sale.setInvoice(request.invoice());
    sale.setCustomerName(request.customerName());
    sale.setSaleDate(effectiveSaleDate);

    List<VoucherResponse.VoucherItemResponse> voucherItems = new ArrayList<>();
    BigDecimal invoiceDiscount = request.discountAmount() != null ? request.discountAmount() : BigDecimal.ZERO;
    BigDecimal grossTotal = BigDecimal.ZERO;

    for (SaleItemForm itemDto : request.items()) {
        int qty = itemDto.quantity();
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero for product: " + itemDto.productId());
        }

        Product product = productRepository.findById(itemDto.productId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + itemDto.productId()));

        if (product.getStockQuantity() < qty) {
            throw new RuntimeException("Insufficient stock for product: " + product.getItem());
        }

        product.setStockQuantity(product.getStockQuantity() - qty);
        productRepository.save(product);

        BigDecimal unitSalesPrice = product.getSalePrice() != null ? product.getSalePrice() : BigDecimal.ZERO;
        BigDecimal lineDiscount = BigDecimal.ZERO;
        BigDecimal grossLine = unitSalesPrice.multiply(BigDecimal.valueOf(qty));
        BigDecimal lineTotal = grossLine.subtract(lineDiscount).max(BigDecimal.ZERO);

        SaleItem saleItem = new SaleItem();
        saleItem.setSale(sale);
        saleItem.setProduct(product);
        saleItem.setQuantity(qty);
        saleItem.setCostPrice(product.getCostPrice());
        saleItem.setSalePrice(unitSalesPrice);
        saleItem.setDiscountPrice(lineDiscount);
        saleItem.setSaleDate(effectiveSaleDate);

        grossTotal = grossTotal.add(grossLine);
        sale.getItems().add(saleItem);

        String itemName = product.getItem() != null ? product.getItem().getItemName() : String.valueOf(product.getProductId());
        String unitName = product.getUnit() != null ? product.getUnit().getUnitName() : "";

        voucherItems.add(new VoucherResponse.VoucherItemResponse(
                product.getProductId(),
                itemName,
                unitName,
                qty,
                unitSalesPrice,
                lineDiscount,
                lineTotal
        ));
    }

    BigDecimal netAmount = grossTotal.subtract(invoiceDiscount).max(BigDecimal.ZERO);
    sale.setTotalAmount(netAmount);
    Sale savedSale = saleRepository.save(sale);

    BigDecimal amountPaid = request.receivedAmount() != null ? request.receivedAmount() : netAmount;
    BigDecimal resolvedChangeAmount = request.changeAmount() != null
            ? request.changeAmount()
            : amountPaid.subtract(netAmount).max(BigDecimal.ZERO);

    String resolvedPaymentMethod = (request.paymentMethod() != null && !request.paymentMethod().isBlank())
            ? request.paymentMethod().trim().toUpperCase()
            : "CASH";

    Payment.Status resolvedStatus = resolvePaymentStatus(request.status());

    Payment payment = new Payment();
    payment.setSale(savedSale);
    payment.setAmount(netAmount);
    payment.setPaymentMethod(resolvedPaymentMethod);
    payment.setStatus(resolvedStatus);
    payment.setNote(request.note());
    payment.setPaymentDate(effectivePaymentDate);

    Payment savedPayment = paymentRepo.save(payment);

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

private Payment.Status resolvePaymentStatus(String status) {
    if (status == null || status.isBlank()) {
        return Payment.Status.COMPLETED;
    }
    try {
        return Payment.Status.valueOf(status.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
        throw new IllegalArgumentException("Invalid payment status: " + status);
    }
}
    // 2. READ (GET ALL PAYMENTS)
    public List<Payment> getAllPayments() {
        return paymentRepo.findAll();
    }

    // 3. READ (GET PAYMENT BY ID)
    public Payment getPaymentById(Long id) {
        return paymentRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
    }

    // 4. DELETE PAYMENT
    @Transactional
    public void deletePayment(Long id) {
        Payment payment = getPaymentById(id);
        paymentRepo.delete(payment);
    }

}