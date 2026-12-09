package com.mckevin.orderflow.order.bdd;

import com.mckevin.orderflow.order.application.InMemoryOrderRepositoryFake;
import com.mckevin.orderflow.order.application.OrderSagaService;
import com.mckevin.orderflow.order.application.RecordingSagaCommandPublisher;
import com.mckevin.orderflow.order.application.port.in.PlaceOrderUseCase.PlaceOrderCommand;
import com.mckevin.orderflow.order.application.port.in.SagaReply;
import com.mckevin.orderflow.order.application.port.out.SagaCommand;
import com.mckevin.orderflow.order.domain.LineId;
import com.mckevin.orderflow.order.domain.OrderId;
import com.mckevin.orderflow.order.domain.OrderStatus;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;

import java.time.Clock;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

public class SagaCommandeSteps {

    private final RecordingSagaCommandPublisher publisher = new RecordingSagaCommandPublisher();
    private final OrderSagaService saga =
            new OrderSagaService(new InMemoryOrderRepositoryFake(), publisher, Clock.systemUTC());
    private OrderId orderId;

    @Étantdonné("une commande de l'offre {string} pour le client {string} au code postal {string}")
    public void uneCommande(String offre, String client, String codePostal) {
        orderId = saga.place(new PlaceOrderCommand(client, offre, "12 rue des Lilas", codePostal, "Limoges")).id();
    }

    @Quand("l'éligibilité est confirmée")
    public void eligibiliteConfirmee() {
        saga.handle(new SagaReply.EligibilityConfirmed(orderId));
    }

    @Quand("l'éligibilité est refusée pour le motif {string}")
    public void eligibiliteRefusee(String motif) {
        saga.handle(new SagaReply.EligibilityRefused(orderId, motif));
    }

    @Quand("la ligne {string} est provisionnée")
    public void ligneProvisionnee(String ligne) {
        saga.handle(new SagaReply.LineProvisioned(orderId, ligne));
    }

    @Quand("le client est facturé avec la facture {string}")
    public void clientFacture(String facture) {
        saga.handle(new SagaReply.CustomerBilled(orderId, facture));
    }

    @Quand("la facturation échoue pour le motif {string}")
    public void facturationEchoue(String motif) {
        saga.handle(new SagaReply.BillingFailed(orderId, motif));
    }

    @Quand("la ligne est supprimée")
    public void ligneSupprimee() {
        saga.handle(new SagaReply.LineDeprovisioned(orderId));
    }

    @Alors("la commande est à l'état {string}")
    public void etatCommande(String etat) {
        assertThat(saga.get(orderId).status()).isEqualTo(OrderStatus.valueOf(etat));
    }

    @Et("les commandes émises sont {string}")
    public void commandesEmises(String noms) {
        assertThat(publisher.published()).extracting(c -> c.getClass().getSimpleName())
                .containsExactlyElementsOf(Arrays.stream(noms.split(",")).map(String::trim).toList());
    }

    @Et("la dernière commande émise demande la suppression de la ligne {string}")
    public void derniereCommandeSuppression(String ligne) {
        assertThat(publisher.last()).isEqualTo(new SagaCommand.DeprovisionLine(orderId, new LineId(ligne)));
    }
}
