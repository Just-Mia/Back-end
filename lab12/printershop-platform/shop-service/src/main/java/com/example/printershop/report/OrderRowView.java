package com.example.printershop.report;

import lombok.Value;

@Value
public class OrderRowView {
    String id;
    String customer;
    String createdAt;
    String positions;
    String units;
}
