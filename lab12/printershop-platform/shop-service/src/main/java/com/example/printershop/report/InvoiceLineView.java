package com.example.printershop.report;

import lombok.Value;

@Value
public class InvoiceLineView {
    String position;
    String name;
    String quantity;
    String unitPrice;
    String lineTotal;
}
