package com.thz.house_paint.api.management;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.thz.house_paint.api.management.input.PaymentSearch;
import com.thz.house_paint.api.management.input.ProductReturnRequest;
import com.thz.house_paint.api.management.output.ApiResponse;
import com.thz.house_paint.api.management.output.ProductReturnDTO;
import com.thz.house_paint.api.management.output.SaleItemTableDTO;
import com.thz.house_paint.api.management.service.PaymentService;
import com.thz.house_paint.api.management.service.ProductReturnService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/returnproduct")
@RequiredArgsConstructor
public class ProductReturnController {
	
    private final ProductReturnService returnProductService;
    private final PaymentService paymentService;

    @GetMapping("/search")
	public List<SaleItemTableDTO> search(@ModelAttribute PaymentSearch search){
    	var response = paymentService.search(search);
		return response;
	}
    
    // 1. CREATE PAYMENT (Complete Payment & Stock Deduct)
    @PostMapping
    public ResponseEntity<ApiResponse<ProductReturnDTO>> saveProductReturn(@RequestBody ProductReturnRequest request) {
    	ProductReturnDTO savedPayment = returnProductService.saveProductReturn(request);
        return ResponseEntity.ok(new ApiResponse<>(true, "Payment Completed Successfully", savedPayment));
    }

    // 2. READ ALL PAYMENTS (GET ALL)
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductReturnDTO>>> getAllReturn() {
        List<ProductReturnDTO> payments = returnProductService.getAllReturn();
        return ResponseEntity.ok(new ApiResponse<>(true, "Fetched all payments successfully", payments));
    }

    // 3. READ PAYMENT BY ID (GET BY ID)
//    @GetMapping("/{id}")
//    public ResponseEntity<ApiResponse<ProductReturnDTO>> getAllReturn(@PathVariable Long id) {
//    	ProductReturnDTO payment = returnProductService.getAllReturn(id);
//        return ResponseEntity.ok(new ApiResponse<>(true, "Payment found successfully", payment));
//    }

    // 4. DELETE PAYMENT
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePayment(@PathVariable Long id) {
        returnProductService.deletePayment(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Payment deleted successfully", null));
    }
}