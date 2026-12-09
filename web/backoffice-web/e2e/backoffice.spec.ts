import { expect, test } from '@playwright/test';

test('le conseiller suit l\'avancement de la migration', async ({ page }) => {
  await page.route('**/migration/routes', (route) => route.fulfill({
    json: {
      migrated: 1, total: 3, progressPercent: 33,
      routes: [
        { feature: 'prise-de-commande', path: '/api/orders/**', target: 'NEW' },
        { feature: 'eligibilite', path: '/api/eligibility/**', target: 'LEGACY' },
        { feature: 'recherche-historique', path: '/api/history/orders/**', target: 'LEGACY' },
      ],
    },
  }));

  await page.goto('/migration');

  await expect(page.getByText('1 / 3 fonctionnalités migrées')).toBeVisible();
  await expect(page.getByRole('row', { name: /prise-de-commande/ })).toContainText('Nouveau service');
});

test('le conseiller débloque une commande en forçant la réponse de facturation', async ({ page }) => {
  const base = { id: 'ORDER-9', customerId: 'CUST-42', offerCode: 'FIBRE-2G', postalCode: '87000', city: 'Limoges',
    invoiceId: null, failureReason: null, placedAt: '2026-12-09T08:00:00Z', lineId: 'LINE-1' };
  const billing = { ...base, status: 'PENDING_BILLING', history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING'] };
  await page.route('**/api/orders/ORDER-9', (r) => r.fulfill({ json: billing }));
  await page.route('**/api/orders/ORDER-9/saga-commands', (r) => r.fulfill({ json: ['CheckEligibility', 'ProvisionLine', 'BillCustomer'] }));
  await page.route('**/api/orders/ORDER-9/saga-replies', (r) => r.fulfill({
    json: { outcome: 'APPLIED', order: { ...billing, status: 'COMPLETED', invoiceId: 'INV-MANUEL-1',
      history: [...billing.history, 'COMPLETED'] } },
  }));

  await page.goto('/commandes');
  await page.getByLabel('Identifiant').fill('ORDER-9');
  await page.getByRole('button', { name: 'Rechercher' }).click();
  await expect(page.getByRole('heading', { name: 'Facturation en attente' })).toBeVisible();

  await page.getByRole('button', { name: 'CUSTOMER_BILLED' }).click();

  await expect(page.getByRole('heading', { name: 'Terminée' })).toBeVisible();
  await expect(page.getByText('INV-MANUEL-1')).toBeVisible();
});
