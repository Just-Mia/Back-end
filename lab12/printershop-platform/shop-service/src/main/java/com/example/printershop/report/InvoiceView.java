package com.example.printershop.report;

import lombok.Value;

import java.util.List;

@Value
public class InvoiceView {
    String number;
    String orderDate;
    String issuedAt;
    String zone;
    String customer;
    String currency;
    List<InvoiceLineView> lines;
    String subtotal;
    String discountPercent;
    String discountAmount;
    String total;
}
