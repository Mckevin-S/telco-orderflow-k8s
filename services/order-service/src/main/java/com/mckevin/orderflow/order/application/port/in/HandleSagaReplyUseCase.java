package com.mckevin.orderflow.order.application.port.in;

public interface HandleSagaReplyUseCase {

    /** Applique la réponse d'un participant de la saga et déclenche l'étape suivante. */
    ReplyOutcome handle(SagaReply reply);

    enum ReplyOutcome {
        /** La réponse a fait avancer la saga. */
        APPLIED,
        /** Réponse déjà traitée (livraison « au moins une fois ») : sans effet. */
        IGNORED_DUPLICATE
    }
}
