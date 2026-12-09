import { canCancel, journey } from './statusLabels';

describe('parcours de commande affiché à l\'abonné', () => {
  it('marque les étapes franchies et l\'étape en cours', () => {
    const steps = journey({ status: 'PENDING_BILLING', history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING'] });
    expect(steps.map((s) => s.state)).toEqual(['done', 'done', 'current', 'todo']);
  });

  it('marque toutes les étapes comme franchies quand la ligne est prête', () => {
    const steps = journey({ status: 'COMPLETED', history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING', 'COMPLETED'] });
    expect(steps.every((s) => s.state === 'done')).toBe(true);
  });

  it('signale l\'étape en échec quand l\'adresse est refusée', () => {
    const steps = journey({ status: 'REJECTED', history: ['PENDING_ELIGIBILITY', 'REJECTED'] });
    expect(steps[0].state).toBe('failed');
    expect(steps[1].state).toBe('todo');
  });

  it('signale l\'échec à l\'étape de facturation pendant la compensation', () => {
    const steps = journey({ status: 'COMPENSATING', history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING', 'COMPENSATING'] });
    expect(steps[2].state).toBe('failed');
  });

  it('n\'autorise l\'annulation qu\'avant la vérification d\'adresse', () => {
    expect(canCancel('PENDING_ELIGIBILITY')).toBe(true);
    expect(canCancel('PENDING_PROVISIONING')).toBe(false);
  });
});
