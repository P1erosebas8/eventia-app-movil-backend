package com.eventia_app_movil_backend.service;

import com.eventia_app_movil_backend.dto.PaymentRequest;
import com.eventia_app_movil_backend.dto.PaymentResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentService {

    private final Map<String, PaymentResponse> approvedTransactions = new ConcurrentHashMap<>();

    public PaymentResponse processCharge(PaymentRequest request) {
        if (request.getAmount() == null || request.getAmount() <= 0) {
            throw new IllegalArgumentException("El monto a pagar debe ser mayor a cero.");
        }

        String cleanCard = request.getCardNumber() != null
                ? request.getCardNumber().replaceAll("\\s+", "")
                : "";
        String currency = (request.getCurrency() != null && !request.getCurrency().isBlank())
                ? request.getCurrency()
                : "PEN";
        String gateway = (request.getGateway() != null && !request.getGateway().isBlank())
                ? request.getGateway()
                : "card";
        int installments = (request.getInstallments() != null && request.getInstallments() > 0)
                ? request.getInstallments()
                : 1;
        String lastFourDigits = cleanCard.length() >= 4
                ? cleanCard.substring(cleanCard.length() - 4)
                : "";
        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String nowIso = Instant.now().toString();

        // Escenario sandbox: fondos insuficientes (tarjeta terminada en 0002)
        if (cleanCard.endsWith("0002")) {
            String detail = "Fondos insuficientes en la cuenta del emisor.";
            return PaymentResponse.builder()
                    .success(false)
                    .message(detail)
                    .statusDetail(detail)
                    .transactionId(transactionId)
                    .status("rejected")
                    .paymentStatus("CANCELLED")
                    .gateway(gateway)
                    .amount(request.getAmount())
                    .currency(currency)
                    .installments(installments)
                    .lastFourDigits(lastFourDigits)
                    .createdAt(nowIso)
                    .build();
        }

        // Escenario sandbox: tarjeta expirada o inválida (tarjeta terminada en 0003)
        if (cleanCard.endsWith("0003")) {
            String detail = "La tarjeta ingresada ha expirado o los datos son inválidos.";
            return PaymentResponse.builder()
                    .success(false)
                    .message(detail)
                    .statusDetail(detail)
                    .transactionId(transactionId)
                    .status("rejected")
                    .paymentStatus("CANCELLED")
                    .gateway(gateway)
                    .amount(request.getAmount())
                    .currency(currency)
                    .installments(installments)
                    .lastFourDigits(lastFourDigits)
                    .createdAt(nowIso)
                    .build();
        }

        String authCode = "AUTH-" + (int) (Math.random() * 900000 + 100000);
        String detail = "Transacción aprobada satisfactoriamente por la entidad bancaria.";

        PaymentResponse approvedResponse = PaymentResponse.builder()
                .success(true)
                .message(detail)
                .statusDetail(detail)
                .transactionId(transactionId)
                .authorizationCode(authCode)
                .status("approved")
                .paymentStatus("PAID")
                .gateway(gateway)
                .amount(request.getAmount())
                .currency(currency)
                .installments(installments)
                .lastFourDigits(lastFourDigits)
                .createdAt(nowIso)
                .build();

        approvedTransactions.put(transactionId, approvedResponse);
        return approvedResponse;
    }

    public boolean isPaymentApproved(String transactionId, String authorizationCode) {
        if (transactionId == null || transactionId.isBlank()) {
            return false;
        }
        PaymentResponse txn = approvedTransactions.get(transactionId.trim());
        if (txn == null || !txn.isSuccess()) {
            return false;
        }
        if (authorizationCode != null && !authorizationCode.isBlank()) {
            return authorizationCode.trim().equals(txn.getAuthorizationCode());
        }
        return true;
    }
}

