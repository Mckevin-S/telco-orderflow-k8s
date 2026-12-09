import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { OrderTracker } from './OrderTracker';

const order = (status: string, history: string[], extra: object = {}) => ({
  id: 'ORDER-1', offerCode: 'FIBRE-2G', city: 'Limoges', status, history,
  lineId: null, failureReason: null, placedAt: '2026-12-09T08:00:00Z', ...extra,
});

const json = (body: unknown, status = 200) =>
  Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));

describe('<OrderTracker />', () => {
  it('affiche l\'avancement et le numéro de ligne', async () => {
    const fetchFn = vi.fn(() => json(order('COMPLETED',
      ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING', 'COMPLETED'], { lineId: 'LINE-001' })));
    render(<OrderTracker fetchFn={fetchFn as unknown as typeof fetch} />);

    await userEvent.type(screen.getByLabelText('Numéro de commande'), 'ORDER-1');
    await userEvent.click(screen.getByRole('button', { name: 'Suivre' }));

    expect(await screen.findByRole('heading', { name: 'Votre ligne est prête' })).toBeInTheDocument();
    expect(screen.getByText('LINE-001')).toBeInTheDocument();
    expect(fetchFn).toHaveBeenCalledWith('/api/orders/ORDER-1');
  });

  it('propose l\'annulation tant que l\'adresse n\'est pas vérifiée, puis l\'applique', async () => {
    const fetchFn = vi.fn()
      .mockImplementationOnce(() => json(order('PENDING_ELIGIBILITY', ['PENDING_ELIGIBILITY'])))
      .mockImplementationOnce(() => json(order('CANCELLED', ['PENDING_ELIGIBILITY', 'CANCELLED'],
        { failureReason: 'Annulée par le client' })));
    render(<OrderTracker fetchFn={fetchFn as unknown as typeof fetch} />);

    await userEvent.type(screen.getByLabelText('Numéro de commande'), 'ORDER-1');
    await userEvent.click(screen.getByRole('button', { name: 'Suivre' }));
    await userEvent.click(await screen.findByRole('button', { name: 'Annuler ma commande' }));

    expect(await screen.findByRole('heading', { name: 'Commande annulée' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Annuler ma commande' })).not.toBeInTheDocument();
  });

  it('explique qu\'aucune commande ne correspond', async () => {
    const fetchFn = vi.fn(() => json({ title: 'Commande introuvable' }, 404));
    render(<OrderTracker fetchFn={fetchFn as unknown as typeof fetch} />);

    await userEvent.type(screen.getByLabelText('Numéro de commande'), 'X');
    await userEvent.click(screen.getByRole('button', { name: 'Suivre' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Aucune commande ne correspond');
  });

  it('distingue une panne du service', async () => {
    const fetchFn = vi.fn(() => json({}, 503));
    render(<OrderTracker fetchFn={fetchFn as unknown as typeof fetch} />);

    await userEvent.type(screen.getByLabelText('Numéro de commande'), 'X');
    await userEvent.click(screen.getByRole('button', { name: 'Suivre' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('momentanément indisponible');
  });
});
