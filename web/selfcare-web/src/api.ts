export type OrderStatus =
  | 'PENDING_ELIGIBILITY'
  | 'PENDING_PROVISIONING'
  | 'PENDING_BILLING'
  | 'COMPENSATING'
  | 'COMPLETED'
  | 'REJECTED'
  | 'CANCELLED';

export interface Order {
  id: string;
  offerCode: string;
  city: string;
  status: OrderStatus;
  history: OrderStatus[];
  lineId: string | null;
  failureReason: string | null;
  placedAt: string;
}

export class OrderNotFoundError extends Error {}

export async function fetchOrder(id: string, fetchFn: typeof fetch = fetch): Promise<Order> {
  const res = await fetchFn(`/api/orders/${encodeURIComponent(id)}`);
  if (res.status === 404 || res.status === 400) throw new OrderNotFoundError(id);
  if (!res.ok) throw new Error(`Erreur ${res.status}`);
  return res.json();
}

export async function cancelOrder(id: string, fetchFn: typeof fetch = fetch): Promise<Order> {
  const res = await fetchFn(`/api/orders/${encodeURIComponent(id)}/cancel`, { method: 'POST' });
  if (!res.ok) throw new Error("L'annulation n'est plus possible");
  return res.json();
}
