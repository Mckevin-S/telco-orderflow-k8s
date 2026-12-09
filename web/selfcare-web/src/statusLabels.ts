import type { OrderStatus } from './api';

/** Libellés compréhensibles par un abonné (pas de jargon technique). */
export const STEP_LABELS: Record<OrderStatus, string> = {
  PENDING_ELIGIBILITY: 'Vérification de votre adresse',
  PENDING_PROVISIONING: 'Création de votre ligne',
  PENDING_BILLING: 'Mise en place de votre abonnement',
  COMPENSATING: 'Annulation en cours',
  COMPLETED: 'Votre ligne est prête',
  REJECTED: 'Adresse non éligible',
  CANCELLED: 'Commande annulée',
};

const JOURNEY: OrderStatus[] = ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING', 'COMPLETED'];

export type StepState = 'done' | 'current' | 'todo' | 'failed';

/** Étapes du parcours nominal, avec l'état de chacune pour cette commande. */
export function journey(order: { status: OrderStatus; history: OrderStatus[] }): { status: OrderStatus; state: StepState }[] {
  const failed = order.status === 'REJECTED' || order.status === 'CANCELLED' || order.status === 'COMPENSATING';
  const lastReached = [...order.history].reverse().find((s) => JOURNEY.includes(s));
  const reachedIndex = lastReached ? JOURNEY.indexOf(lastReached) : 0;
  return JOURNEY.map((status, i) => {
    if (order.status === 'COMPLETED' || i < reachedIndex) return { status, state: 'done' as const };
    if (i === reachedIndex) return { status, state: failed ? ('failed' as const) : ('current' as const) };
    return { status, state: 'todo' as const };
  });
}

export const canCancel = (status: OrderStatus) => status === 'PENDING_ELIGIBILITY';
