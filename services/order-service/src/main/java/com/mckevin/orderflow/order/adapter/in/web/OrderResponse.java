package com.mckevin.orderflow.order.adapter.in.web;

import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.InvoiceId;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(String id, String customerId, String offerCode, String postalCode, String city,
                            String status, List<String> history, String lineId, String invoiceId,
                            String failureReason, Instant placedAt) {

    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id().toString(),
                order.customerId().value(),
                order.offerCode().value(),
                order.address().postalCode(),
                order.address().city(),
                order.status().name(),
                order.history().stream().map(OrderStatus::name).toList(),
                order.lineId().map(LineId::value).orElse(null),
                order.invoiceId().map(InvoiceId::value).orElse(null),
                order.failureReason().orElse(null),
                order.placedAt());
    }
}
