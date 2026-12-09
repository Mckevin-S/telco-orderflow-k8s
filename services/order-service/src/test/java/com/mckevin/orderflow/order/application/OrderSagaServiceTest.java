package com.mckevin.orderflow.order.application;

import com.mckevin.orderflow.order.application.port.in.HandleSagaReplyUseCase.ReplyOutcome;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase.PlaceOrderCommand;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.domain.IllegalOrderTransitionException;
import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.Order;
import com.mckevin.orderflow.order.domain.OrderId;
import com.mckevin.orderflow.order.domain.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Orchestrateur de la saga de commande")
class OrderSagaServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T08:00:00Z");

    private InMemoryOrderRepositoryFake orders;
    private RecordingSagaCommandPublisher publisher;
    private OrderSagaService saga;

    @BeforeEach
    void setUp() {
        orders = new InMemoryOrderRepositoryFake();
        publisher = new RecordingSagaCommandPublisher();
        saga = new OrderSagaService(orders, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Order placeOrder() {
        return saga.place(new PlaceOrderCommand("CUST-42", "fibre-2g", "12 rue des Lilas", "87000", "Limoges"));
    }

    @Test
    void enregistre_la_commande_et_demande_la_verification_d_eligibilite() {
        Order order = placeOrder();

        assertThat(orders.findById(order.id())).isPresent();
        assertThat(order.placedAt()).isEqualTo(NOW);
        assertThat(publisher.published()).singleElement()
                .isInstanceOf(SagaCommand.CheckEligibility.class)
                .extracting(SagaCommand::orderId).isEqualTo(order.id());
    }

    @Test
    void enchaine_provisioning_puis_facturation_sur_le_chemin_nominal() {
        OrderId id = placeOrder().id();

        saga.handle(new SagaReply.EligibilityConfirmed(id));
        saga.handle(new SagaReply.LineProvisioned(id, "LINE-001"));
        ReplyOutcome outcome = saga.handle(new SagaReply.CustomerBilled(id, "INV-001"));

        assertThat(outcome).isEqualTo(ReplyOutcome.APPLIED);
        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(publisher.published()).extracting(c -> c.getClass().getSimpleName())
                .containsExactly("CheckEligibility", "ProvisionLine", "BillCustomer");
        assertThat(publisher.last()).isEqualTo(
                new SagaCommand.BillCustomer(id, saga.get(id).customerId(), saga.get(id).offerCode(), new LineId("LINE-001")));
    }

    @Test
    void n_emet_plus_rien_quand_l_eligibilite_est_refusee() {
        OrderId id = placeOrder().id();

        saga.handle(new SagaReply.EligibilityRefused(id, "Hors zone fibre"));

        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.REJECTED);
        assertThat(publisher.published()).hasSize(1);
    }

    @Test
    void annule_sans_compensation_quand_le_provisioning_echoue() {
        OrderId id = placeOrder().id();
        saga.handle(new SagaReply.EligibilityConfirmed(id));

        saga.handle(new SagaReply.ProvisioningFailed(id, "Équipement indisponible"));

        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(publisher.published()).noneMatch(SagaCommand.DeprovisionLine.class::isInstance);
    }

    @Test
    void demande_la_suppression_de_la_ligne_quand_la_facturation_echoue() {
        OrderId id = placeOrder().id();
        saga.handle(new SagaReply.EligibilityConfirmed(id));
        saga.handle(new SagaReply.LineProvisioned(id, "LINE-001"));

        saga.handle(new SagaReply.BillingFailed(id, "Mandat SEPA invalide"));

        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.COMPENSATING);
        assertThat(publisher.last()).isEqualTo(new SagaCommand.DeprovisionLine(id, new LineId("LINE-001")));

        saga.handle(new SagaReply.LineDeprovisioned(id));
        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void ignore_une_reponse_recue_deux_fois_sans_reemettre_de_commande() {
        OrderId id = placeOrder().id();
        saga.handle(new SagaReply.EligibilityConfirmed(id));
        int publishedBefore = publisher.published().size();

        ReplyOutcome outcome = saga.handle(new SagaReply.EligibilityConfirmed(id));

        assertThat(outcome).isEqualTo(ReplyOutcome.IGNORED_DUPLICATE);
        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.PENDING_PROVISIONING);
        assertThat(publisher.published()).hasSize(publishedBefore);
    }

    @Test
    void ignore_une_reponse_d_eligibilite_arrivee_apres_l_annulation_du_client() {
        OrderId id = placeOrder().id();
        saga.cancel(id);

        ReplyOutcome outcome = saga.handle(new SagaReply.EligibilityConfirmed(id));

        assertThat(outcome).isEqualTo(ReplyOutcome.IGNORED_DUPLICATE);
        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void refuse_une_reponse_qui_arrive_avant_son_etape() {
        OrderId id = placeOrder().id();

        assertThatThrownBy(() -> saga.handle(new SagaReply.CustomerBilled(id, "INV-001")))
                .isInstanceOf(IllegalOrderTransitionException.class);
        assertThat(saga.get(id).status()).isEqualTo(OrderStatus.PENDING_ELIGIBILITY);
    }

    @Test
    void signale_une_commande_inconnue() {
        OrderId unknown = OrderId.generate();

        assertThatThrownBy(() -> saga.handle(new SagaReply.EligibilityConfirmed(unknown)))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining(unknown.toString());
    }
}
