package com.thz.house_paint.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
@Table(name = "product_return")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "return_id")
    private Long returnId;

    @Column(name = "return_number", nullable = false)
    private String returnNumber;
    
    @Column(name = "customer_name")
    private String customerName;
    
    @Column(name = "invoice")
    private String invoice;
    
    @Column(name = "total_amount")
    private BigDecimal totalAmount;
    
    @Column(name = "refund_amount")
    private BigDecimal refundAmount;
    
    @Column(name = "cost_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal costPrice = BigDecimal.ZERO;

    @Column(name = "sales_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal salePrice = BigDecimal.ZERO;

    @Column(name = "return_date", nullable = false, updatable = false)
    private LocalDateTime returnDate;
    
    @OneToMany(mappedBy = "productReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnoreProperties("productReturn")
    private List<ProductReturnItem> returnItems = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
    	if(this.returnDate == null) {
    		this.returnDate = LocalDateTime.now();
    	}
    }
    
    public void addReturnProduct(ProductReturnItem items) {
    	returnItems.add(items);
    	items.setProductReturn(this);
    }
}
