import { useState, type FormEvent } from 'react';
import { cancelOrder, fetchOrder, OrderNotFoundError, type Order } from './api';
import { canCancel, journey, STEP_LABELS } from './statusLabels';

const STATE_ICONS = { done: '✓', current: '…', todo: '○', failed: '✕' } as const;

export function OrderTracker({ fetchFn = fetch }: { fetchFn?: typeof fetch }) {
  const [orderId, setOrderId] = useState('');
  const [order, setOrder] = useState<Order | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function search(e: FormEvent) {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      setOrder(await fetchOrder(orderId.trim(), fetchFn));
    } catch (err) {
      setOrder(null);
      setError(err instanceof OrderNotFoundError
        ? 'Aucune commande ne correspond à ce numéro.'
        : 'Le service est momentanément indisponible. Réessayez dans quelques minutes.');
    } finally {
      setLoading(false);
    }
  }

  async function cancel() {
    if (!order) return;
    try {
      setOrder(await cancelOrder(order.id, fetchFn));
    } catch (err) {
      setError((err as Error).message);
    }
  }

  return (
    <main className="tracker">
      <h1>Suivre ma commande</h1>
      <form onSubmit={search} role="search">
        <label htmlFor="order-id">Numéro de commande</label>
        <input id="order-id" value={orderId} onChange={(e) => setOrderId(e.target.value)}
               placeholder="ex. 5f1c2a…" required />
        <button type="submit" disabled={loading}>{loading ? 'Recherche…' : 'Suivre'}</button>
      </form>

      {error && <p role="alert" className="error">{error}</p>}

      {order && (
        <section aria-label="Avancement de la commande">
          <h2>{STEP_LABELS[order.status]}</h2>
          <p>Offre {order.offerCode} – {order.city}</p>
          <ol className="steps">
            {journey(order).map(({ status, state }) => (
              <li key={status} className={state} aria-current={state === 'current' ? 'step' : undefined}>
                <span aria-hidden="true">{STATE_ICONS[state]}</span> {STEP_LABELS[status]}
              </li>
            ))}
          </ol>
          {order.failureReason && <p className="reason">Motif : {order.failureReason}</p>}
          {order.lineId && <p>Votre numéro de ligne : <strong>{order.lineId}</strong></p>}
          {canCancel(order.status) && (
            <button type="button" onClick={cancel}>Annuler ma commande</button>
          )}
        </section>
      )}
    </main>
  );
}
