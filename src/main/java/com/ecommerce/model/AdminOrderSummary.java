package com.ecommerce.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AdminOrderSummary {
    private final int id;
    private final String customerEmail;
    private final BigDecimal totalAmount;
    private final String status;
    private final String paymentMethod;
    private final String paymentStatus;
    private final LocalDateTime createdAt;

    public AdminOrderSummary(int id, String customerEmail, BigDecimal totalAmount, String status,
                             String paymentMethod, String paymentStatus, LocalDateTime createdAt) {
        this.id=id; this.customerEmail=customerEmail; this.totalAmount=totalAmount; this.status=status;
        this.paymentMethod=paymentMethod; this.paymentStatus=paymentStatus; this.createdAt=createdAt;
    }
    public int getId(){return id;} public String getCustomerEmail(){return customerEmail;}
    public BigDecimal getTotalAmount(){return totalAmount;} public String getStatus(){return status;}
    public String getPaymentMethod(){return paymentMethod;} public String getPaymentStatus(){return paymentStatus;}
    public LocalDateTime getCreatedAt(){return createdAt;}
}
