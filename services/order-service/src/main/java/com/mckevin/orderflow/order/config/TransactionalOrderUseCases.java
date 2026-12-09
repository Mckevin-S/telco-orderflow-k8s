package com.mckevin.orderflow.order.config;

import com.mckevin.orderflow.order.application.OrderSagaService;
import com.mckevin.orderflow.order.application.port.in.CancelOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.GetOrderQuery;
import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Décorateur transactionnel : l'état de la commande et la ligne d'outbox sont écrits
 * dans une seule transaction PostgreSQL. Le cœur hexagonal reste sans Spring.
 */
public class TransactionalOrderUseCases implements PlaceOrderUseCase, HandleSagaReplyUseCase,
        CancelOrderUseCase, GetOrderQuery {

    private final OrderSagaService delegate;
    private final TransactionTemplate tx;

    public TransactionalOrderUseCases(OrderSagaService delegate, TransactionTemplate tx) {
        this.delegate = delegate;
        this.tx = tx;
    }

    @Override
    public Order place(PlaceOrderCommand command) {
        return tx.execute(status -> delegate.place(command));
    }

    @Override
    public ReplyOutcome handle(SagaReply reply) {
        return tx.execute(status -> delegate.handle(reply));
    }

    @Override
    public Order cancel(OrderId orderId) {
        return tx.execute(status -> delegate.cancel(orderId));
    }

    @Override
    public Order get(OrderId orderId) {
        return tx.execute(status -> delegate.get(orderId));
    }
}
