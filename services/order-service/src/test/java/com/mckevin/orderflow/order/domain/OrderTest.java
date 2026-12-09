package com.mckevin.orderflow.order.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Commande télécom")
class OrderTest {

    private static final Instant NOW = Instant.parse("2026-12-09T08:00:00Z");

    private static Order newOrder() {
        return Order.place(
                OrderId.generate(),
                new CustomerId("CUST-42"),
                OfferCode.of("FIBRE-2G"),
                new InstallationAddress("12 rue des Lilas", "87000", "Limoges"),
                NOW);
    }

    @Nested
    @DisplayName("à la création")
    class Creation {

        @Test
        void attend_la_verification_d_eligibilite() {
            Order order = newOrder();

            assertThat(order.status()).isEqualTo(OrderStatus.PENDING_ELIGIBILITY);
            assertThat(order.placedAt()).isEqualTo(NOW);
            assertThat(order.history()).containsExactly(OrderStatus.PENDING_ELIGIBILITY);
        }

        @Test
        void refuse_un_code_postal_invalide() {
            assertThatThrownBy(() -> new InstallationAddress("12 rue des Lilas", "8700", "Limoges"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("code postal");
        }

        @Test
        void refuse_un_code_d_offre_vide() {
            assertThatThrownBy(() -> OfferCode.of(" "))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void refuse_les_objets_valeur_incomplets() {
            assertThatThrownBy(() -> new CustomerId(" ")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new LineId("")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new InvoiceId(null)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new InstallationAddress(" ", "87000", "Limoges")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new InstallationAddress("1 rue", "87000", "")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> OfferCode.of("FIBRE 2G!")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new OrderId(null)).isInstanceOf(NullPointerException.class);
        }

        @Test
        void relit_un_identifiant_de_commande() {
            OrderId id = OrderId.generate();
            assertThat(OrderId.of(id.toString())).isEqualTo(id);
        }

        @Test
        void exige_un_motif_d_echec() {
            Order order = newOrder();
            assertThatThrownBy(() -> order.refuseEligibility(" ")).isInstanceOf(IllegalArgumentException.class);
            assertThat(order.status()).isEqualTo(OrderStatus.PENDING_ELIGIBILITY);
        }

        @Test
        void normalise_le_code_d_offre_en_majuscules() {
            assertThat(OfferCode.of("fibre-2g").value()).isEqualTo("FIBRE-2G");
        }
    }

    @Nested
    @DisplayName("chemin nominal")
    class HappyPath {

        @Test
        void passe_par_eligibilite_provisioning_et_facturation_puis_se_termine() {
            Order order = newOrder();

            order.confirmEligibility();
            assertThat(order.status()).isEqualTo(OrderStatus.PENDING_PROVISIONING);

            order.markProvisioned(new LineId("LINE-001"));
            assertThat(order.status()).isEqualTo(OrderStatus.PENDING_BILLING);
            assertThat(order.lineId()).contains(new LineId("LINE-001"));

            order.markBilled(new InvoiceId("INV-001"));
            assertThat(order.status()).isEqualTo(OrderStatus.COMPLETED);
            assertThat(order.invoiceId()).contains(new InvoiceId("INV-001"));
            assertThat(order.status().isTerminal()).isTrue();
        }
    }

    @Nested
    @DisplayName("échecs et compensation")
    class Failures {

        @Test
        void est_rejetee_si_l_adresse_n_est_pas_eligible() {
            Order order = newOrder();

            order.refuseEligibility("Adresse hors zone fibre");

            assertThat(order.status()).isEqualTo(OrderStatus.REJECTED);
            assertThat(order.failureReason()).contains("Adresse hors zone fibre");
        }

        @Test
        void est_annulee_si_le_provisioning_echoue() {
            Order order = newOrder();
            order.confirmEligibility();

            order.failProvisioning("Équipement indisponible");

            assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.failureReason()).contains("Équipement indisponible");
        }

        @Test
        void compense_la_ligne_si_la_facturation_echoue_puis_est_annulee() {
            Order order = newOrder();
            order.confirmEligibility();
            order.markProvisioned(new LineId("LINE-001"));

            order.failBilling("Mandat SEPA invalide");
            assertThat(order.status()).isEqualTo(OrderStatus.COMPENSATING);

            order.markDeprovisioned();
            assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.history()).containsExactly(
                    OrderStatus.PENDING_ELIGIBILITY,
                    OrderStatus.PENDING_PROVISIONING,
                    OrderStatus.PENDING_BILLING,
                    OrderStatus.COMPENSATING,
                    OrderStatus.CANCELLED);
        }
    }

    @Nested
    @DisplayName("annulation par le client")
    class CustomerCancellation {

        @Test
        void est_possible_tant_que_l_eligibilite_n_est_pas_verifiee() {
            Order order = newOrder();

            order.cancelByCustomer();

            assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.failureReason()).contains("Annulée par le client");
        }

        @Test
        void est_refusee_une_fois_le_provisioning_lance() {
            Order order = newOrder();
            order.confirmEligibility();

            assertThatThrownBy(order::cancelByCustomer)
                    .isInstanceOf(IllegalOrderTransitionException.class)
                    .hasMessageContaining("PENDING_PROVISIONING");
        }
    }

    @Nested
    @DisplayName("transitions interdites")
    class ForbiddenTransitions {

        @Test
        void interdit_de_facturer_avant_le_provisioning() {
            Order order = newOrder();

            assertThatThrownBy(() -> order.markBilled(new InvoiceId("INV-001")))
                    .isInstanceOf(IllegalOrderTransitionException.class);
        }

        @Test
        void interdit_toute_transition_depuis_un_etat_terminal() {
            Order order = newOrder();
            order.refuseEligibility("Hors zone");

            assertThatThrownBy(order::confirmEligibility)
                    .isInstanceOf(IllegalOrderTransitionException.class)
                    .hasMessageContaining("REJECTED");
        }
    }

    @Nested
    @DisplayName("réhydratation depuis la persistance")
    class Restoration {

        @Test
        void reprend_l_etat_et_l_historique_sans_rejouer_les_transitions() {
            Order order = Order.restore(OrderId.generate(), new CustomerId("CUST-42"), OfferCode.of("FIBRE-2G"),
                    new InstallationAddress("12 rue des Lilas", "87000", "Limoges"), NOW,
                    java.util.List.of(OrderStatus.PENDING_ELIGIBILITY, OrderStatus.PENDING_PROVISIONING,
                            OrderStatus.PENDING_BILLING),
                    new LineId("LINE-001"), null, null);

            assertThat(order.status()).isEqualTo(OrderStatus.PENDING_BILLING);
            assertThat(order.lineId()).contains(new LineId("LINE-001"));
            order.markBilled(new InvoiceId("INV-001"));
            assertThat(order.status()).isEqualTo(OrderStatus.COMPLETED);
        }

        @Test
        void refuse_un_historique_vide() {
            assertThatThrownBy(() -> Order.restore(OrderId.generate(), new CustomerId("C"), OfferCode.of("FIBRE-2G"),
                    new InstallationAddress("r", "87000", "Limoges"), NOW, java.util.List.of(), null, null, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
