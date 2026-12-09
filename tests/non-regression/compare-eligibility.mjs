// Rejoue des cas d'éligibilité sur le legacy et sur billing-adapter, et compare les décisions.
// Une seule divergence bloque la bascule de la route « eligibilite » (docs/migration).
import { writeFileSync } from 'node:fs';

const env = process.argv.includes('--env') ? process.argv[process.argv.indexOf('--env') + 1] : 'local';
const LEGACY = process.env.LEGACY_OMS_URI ?? 'http://localhost:8090';
const NEW = process.env.BILLING_ADAPTER_URI ?? 'http://localhost:5080';

const cases = [
  ['FIBRE-2G', '87000'], ['FIBRE-2G', '13001'], ['FIBRE-500M', '69003'],
  ['MOBILE-20GO', '29200'], ['SATELLITE-1G', '87000'],
];

async function legacyDecision(offer, postalCode) {
  const xml = await (await fetch(`${LEGACY}/oms/eligibility?offer=${offer}&postalCode=${postalCode}`)).text();
  return /<eligible>true<\/eligible>/.test(xml);
}

async function newDecision(offer, postalCode) {
  const res = await fetch(`${NEW}/api/commands`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ messageId: crypto.randomUUID(), commandType: 'CheckEligibility', orderId: crypto.randomUUID(),
      offerCode: offer, street: '1 rue', postalCode, city: 'Ville', occurredAt: new Date().toISOString() }),
  });
  return (await res.json()).reply.type === 'ELIGIBILITY_CONFIRMED';
}

const results = [];
for (const [offer, postalCode] of cases) {
  const [legacy, next] = await Promise.all([legacyDecision(offer, postalCode), newDecision(offer, postalCode)]);
  results.push({ offer, postalCode, legacy, next, identical: legacy === next });
}
writeFileSync(new URL('./report.json', import.meta.url), JSON.stringify({ env, results }, null, 2));
const divergences = results.filter((r) => !r.identical);
console.table(results);
if (divergences.length) {
  console.error(`${divergences.length} divergence(s) : bascule bloquée.`);
  process.exit(1);
}
