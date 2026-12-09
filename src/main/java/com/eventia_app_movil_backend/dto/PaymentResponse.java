package com.eventia_app_movil_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private boolean success;
    private String message;
    private String statusDetail;
    private String transactionId;
    private String authorizationCode;
    private String status;
    private String paymentStatus;
    private String gateway;
    private Double amount;
    private String currency;
    private Integer installments;
    private String lastFourDigits;
    private String createdAt;
}

