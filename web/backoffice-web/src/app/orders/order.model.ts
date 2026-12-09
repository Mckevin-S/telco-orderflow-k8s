export type OrderStatus =
  | 'PENDING_ELIGIBILITY' | 'PENDING_PROVISIONING' | 'PENDING_BILLING'
  | 'COMPENSATING' | 'COMPLETED' | 'REJECTED' | 'CANCELLED';

export interface Order {
  id: string;
  customerId: string;
  offerCode: string;
  postalCode: string;
  city: string;
  status: OrderStatus;
  history: OrderStatus[];
  lineId: string | null;
  invoiceId: string | null;
  failureReason: string | null;
  placedAt: string;
}

export type SagaReplyType =
  | 'ELIGIBILITY_CONFIRMED' | 'ELIGIBILITY_REFUSED'
  | 'LINE_PROVISIONED' | 'PROVISIONING_FAILED'
  | 'CUSTOMER_BILLED' | 'BILLING_FAILED'
  | 'LINE_DEPROVISIONED';

/** Réponses attendues selon l'état : seules celles-ci sont proposées au conseiller. */
export const EXPECTED_REPLIES: Partial<Record<OrderStatus, SagaReplyType[]>> = {
  PENDING_ELIGIBILITY: ['ELIGIBILITY_CONFIRMED', 'ELIGIBILITY_REFUSED'],
  PENDING_PROVISIONING: ['LINE_PROVISIONED', 'PROVISIONING_FAILED'],
  PENDING_BILLING: ['CUSTOMER_BILLED', 'BILLING_FAILED'],
  COMPENSATING: ['LINE_DEPROVISIONED'],
};

export const STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING_ELIGIBILITY: 'Éligibilité en attente',
  PENDING_PROVISIONING: 'Provisioning en attente',
  PENDING_BILLING: 'Facturation en attente',
  COMPENSATING: 'Compensation en cours',
  COMPLETED: 'Terminée',
  REJECTED: 'Rejetée',
  CANCELLED: 'Annulée',
};
