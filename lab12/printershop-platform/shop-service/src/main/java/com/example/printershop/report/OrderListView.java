package com.example.printershop.report;

import lombok.Value;

import java.util.List;

@Value
public class OrderListView {
    String generatedAt;
    String zone;
    String totalCount;
    List<OrderRowView> rows;
}
