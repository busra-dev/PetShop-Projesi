package com.busra.petshop.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

public class IyzicoFraudBildirim {
    @JsonAlias("paymentId")
    private String paymentId;
    private Integer fraudStatus;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public Integer getFraudStatus() { return fraudStatus; }
    public void setFraudStatus(Integer fraudStatus) { this.fraudStatus = fraudStatus; }
}
