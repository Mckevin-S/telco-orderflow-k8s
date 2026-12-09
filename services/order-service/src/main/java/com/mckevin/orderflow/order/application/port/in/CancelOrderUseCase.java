package com.mckevin.orderflow.order.application.port.in;

import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;

public interface CancelOrderUseCase {

    Order cancel(OrderId orderId);
}
