import { expect, test } from '@playwright/test';

// L'API est simulée : ce test vérifie le parcours de l'abonné dans un vrai navigateur.
test('l\'abonné suit sa commande jusqu\'à la ligne prête', async ({ page }) => {
  await page.route('**/api/orders/ORDER-42', (route) => route.fulfill({
    json: {
      id: 'ORDER-42', offerCode: 'FIBRE-2G', city: 'Limoges', status: 'PENDING_BILLING',
      history: ['PENDING_ELIGIBILITY', 'PENDING_PROVISIONING', 'PENDING_BILLING'],
      lineId: 'LINE-001', failureReason: null, placedAt: '2026-12-09T08:00:00Z',
    },
  }));

  await page.goto('/');
  await page.getByLabel('Numéro de commande').fill('ORDER-42');
  await page.getByRole('button', { name: 'Suivre' }).click();

  await expect(page.getByRole('heading', { name: 'Mise en place de votre abonnement' })).toBeVisible();
  await expect(page.locator('li[aria-current="step"]')).toContainText('Mise en place de votre abonnement');
  await expect(page.getByText('LINE-001')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Annuler ma commande' })).toHaveCount(0);
});

test('l\'abonné annule une commande encore en vérification', async ({ page }) => {
  const base = { id: 'ORDER-7', offerCode: 'MOBILE-20GO', city: 'Lyon', lineId: null, placedAt: '2026-12-09T08:00:00Z' };
  await page.route('**/api/orders/ORDER-7', (route) => route.fulfill({
    json: { ...base, status: 'PENDING_ELIGIBILITY', history: ['PENDING_ELIGIBILITY'], failureReason: null },
  }));
  await page.route('**/api/orders/ORDER-7/cancel', (route) => route.fulfill({
    json: { ...base, status: 'CANCELLED', history: ['PENDING_ELIGIBILITY', 'CANCELLED'], failureReason: 'Annulée par le client' },
  }));

  await page.goto('/');
  await page.getByLabel('Numéro de commande').fill('ORDER-7');
  await page.getByRole('button', { name: 'Suivre' }).click();
  await page.getByRole('button', { name: 'Annuler ma commande' }).click();

  await expect(page.getByRole('heading', { name: 'Commande annulée' })).toBeVisible();
  await expect(page.getByText('Motif : Annulée par le client')).toBeVisible();
});
