// Test de charge k6 : prise de commande via la passerelle, avec seuils alignés sur le SLO.
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    montee_en_charge: {
      executor: 'ramping-arrival-rate',
      startRate: 5,
      timeUnit: '1s',
      preAllocatedVUs: 50,
      stages: [
        { target: 50, duration: '2m' },  // 50 commandes/s
        { target: 50, duration: '5m' },
        { target: 0, duration: '1m' },
      ],
    },
  },
  thresholds: {
    'http_req_failed{name:prise-de-commande}': ['rate<0.005'],
    'http_req_duration{name:prise-de-commande}': ['p(95)<300'],
    checks: ['rate>0.99'],
  },
};

const OFFERS = ['FIBRE-500M', 'FIBRE-2G', 'MOBILE-20GO', 'MOBILE-100GO'];
const POSTAL_CODES = ['87000', '69003', '75011', '33000', '44000'];

export default function () {
  const payload = JSON.stringify({
    customerId: `LOAD-${__VU}-${__ITER}`,
    offerCode: OFFERS[__ITER % OFFERS.length],
    street: '12 rue des Lilas',
    postalCode: POSTAL_CODES[__VU % POSTAL_CODES.length],
    city: 'Limoges',
  });
  const created = http.post(`${BASE_URL}/api/orders`, payload, {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: 'prise-de-commande' },
  });
  check(created, {
    'commande créée (201)': (r) => r.status === 201,
    'saga démarrée': (r) => r.json('status') === 'PENDING_ELIGIBILITY',
  });
  if (created.status === 201) {
    const read = http.get(`${BASE_URL}/api/orders/${created.json('id')}`, { tags: { name: 'suivi' } });
    check(read, { 'commande lisible': (r) => r.status === 200 });
  }
  sleep(0.1);
}
