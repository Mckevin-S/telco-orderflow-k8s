'use strict';

const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const createApp = require('../src/app');
const FileStore = require('../src/store');
const xml = require('../src/xml');

let server;
let base;

before(async () => {
  server = http.createServer(createApp(new FileStore(null)));
  await new Promise((resolve) => server.listen(0, resolve));
  base = `http://127.0.0.1:${server.address().port}`;
});

after(() => server.close());

const form = (fields) => new URLSearchParams(fields).toString();

test('expose son état de santé en XML', async () => {
  const res = await fetch(`${base}/oms/health`);
  assert.equal(res.status, 200);
  assert.equal(res.headers.get('x-served-by'), 'legacy-oms');
  assert.match(await res.text(), /<status>UP<\/status>/);
});

test('répond à l\'éligibilité fibre selon le département', async () => {
  const ok = await (await fetch(`${base}/oms/eligibility?postalCode=87000&offer=fibre-2g`)).text();
  const ko = await (await fetch(`${base}/oms/eligibility?postalCode=13001&offer=FIBRE-2G`)).text();
  assert.match(ok, /<eligible>true<\/eligible>/);
  assert.match(ko, /<eligible>false<\/eligible>/);
});

test('refuse un code postal invalide', async () => {
  const res = await fetch(`${base}/oms/eligibility?postalCode=870&offer=FIBRE-2G`);
  assert.equal(res.status, 400);
  assert.match(await res.text(), /<fault>/);
});

test('crée une commande depuis un formulaire puis la relit et la retrouve par client', async () => {
  const created = await fetch(`${base}/oms/orders`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: form({ customerId: 'CUST-42', offerCode: 'fibre-2g', postalCode: '87000' })
  });
  assert.equal(created.status, 201);
  const body = await created.text();
  const id = body.match(/<id>(OMS-[A-F0-9]+)<\/id>/)[1];
  assert.match(body, /<offerCode>FIBRE-2G<\/offerCode>/);

  const read = await fetch(`${base}/oms/orders/${id}`);
  assert.equal(read.status, 200);

  const list = await (await fetch(`${base}/oms/orders?customerId=CUST-42`)).text();
  assert.match(list, /<orders count="1">/);
});

test('signale une commande inconnue', async () => {
  const res = await fetch(`${base}/oms/orders/OMS-UNKNOWN`);
  assert.equal(res.status, 404);
});

test('échappe les caractères spéciaux XML', () => {
  assert.equal(xml.element('a', { b: '<x & "y">' }), '<a><b>&lt;x &amp; &quot;y&quot;&gt;</b></a>');
});
