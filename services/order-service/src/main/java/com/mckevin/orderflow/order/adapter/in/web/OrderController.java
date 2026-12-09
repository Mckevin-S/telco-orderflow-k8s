package com.mckevin.orderflow.order.adapter.in.web;

import com.mckevin.orderflow.order.adapter.out.messaging.LoggingSagaCommandPublisher;
import com.mckevin.orderflow.order.application.port.in.CancelOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.GetOrderQuery;
import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase;
import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase.ReplyOutcome;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase.PlaceOrderCommand;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final PlaceOrderUseCase placeOrder;
    private final HandleSagaReplyUseCase handleReply;
    private final CancelOrderUseCase cancelOrder;
    private final GetOrderQuery getOrder;
    private final LoggingSagaCommandPublisher commandLog;

    public OrderController(PlaceOrderUseCase placeOrder, HandleSagaReplyUseCase handleReply,
                           CancelOrderUseCase cancelOrder, GetOrderQuery getOrder,
                           LoggingSagaCommandPublisher commandLog) {
        this.placeOrder = placeOrder;
        this.handleReply = handleReply;
        this.cancelOrder = cancelOrder;
        this.getOrder = getOrder;
        this.commandLog = commandLog;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> place(@Valid @RequestBody PlaceOrderRequest request) {
        Order order = placeOrder.place(new PlaceOrderCommand(request.customerId(), request.offerCode(),
                request.street(), request.postalCode(), request.city()));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(order.id().value()).toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable String id) {
        return OrderResponse.from(getOrder.get(OrderId.of(id)));
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable String id) {
        return OrderResponse.from(cancelOrder.cancel(OrderId.of(id)));
    }

    /**
     * Simule la réponse d'un participant (lot 1, avant Kafka) : utile pour les démos et les tests E2E.
     */
    @PostMapping("/{id}/saga-replies")
    public Map<String, Object> reply(@PathVariable String id, @Valid @RequestBody SagaReplyRequest request) {
        OrderId orderId = OrderId.of(id);
        ReplyOutcome outcome = handleReply.handle(request.toReply(orderId));
        return Map.of("outcome", outcome, "order", OrderResponse.from(getOrder.get(orderId)));
    }

    @GetMapping("/{id}/saga-commands")
    public List<String> sagaCommands(@PathVariable String id) {
        OrderId orderId = OrderId.of(id);
        getOrder.get(orderId);
        return commandLog.sentFor(orderId).stream().map(c -> c.getClass().getSimpleName()).toList();
    }
}
