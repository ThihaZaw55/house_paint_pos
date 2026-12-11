package com.thz.house_paint.api.management.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.thz.house_paint.api.management.input.PaymentForm;
import com.thz.house_paint.api.management.input.PaymentSearch;
import com.thz.house_paint.api.management.input.PurchaseSearch;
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

        // 1. Sale Header တည်ဆောက်ခြင်း
        Sale sale = new Sale();
        sale.setInvoice(request.invoice());
        sale.setCustomerName(request.customerName());
        sale.setTotalAmount(request.totalAmount());
        sale.setSaleDate(effectiveSaleDate);

        List<VoucherResponse.VoucherItemResponse> voucherItems = new ArrayList<>();

        // 2. Sale Items များကို ဖြည့်စွက်ပြီး Product Stock များကို နှုတ်ခြင်း
        for (SaleItemForm itemDto : request.items()) {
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
            saleItem.setSalesPrice(unitSalesPrice);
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