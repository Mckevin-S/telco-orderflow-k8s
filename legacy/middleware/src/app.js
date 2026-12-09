'use strict';

var url = require('url');
var querystring = require('querystring');
var xml = require('./xml');

// Départements couverts par la fibre dans l'ancien référentiel (codé en dur, comme à l'époque).
var FIBRE_DEPARTMENTS = ['75', '69', '87', '33', '44'];

function send(res, status, body) {
  res.writeHead(status, { 'Content-Type': 'application/xml; charset=utf-8', 'X-Served-By': 'legacy-oms' });
  res.end(xml.document(body));
}

function fault(res, status, message) {
  send(res, status, xml.element('fault', { code: status, message: message }));
}

function orderXml(o) {
  return xml.element('order', {
    id: o.id, customerId: o.customerId, offerCode: o.offerCode, postalCode: o.postalCode,
    status: o.status, createdAt: o.createdAt
  });
}

function readForm(req, callback) {
  var chunks = [];
  req.on('data', function (c) { chunks.push(c); });
  req.on('end', function () { callback(querystring.parse(Buffer.concat(chunks).toString('utf8'))); });
}

function createApp(store) {
  return function handler(req, res) {
    var parsed = url.parse(req.url, true);
    var path = parsed.pathname;

    if (req.method === 'GET' && path === '/oms/health') {
      return send(res, 200, xml.element('health', { status: 'UP', version: '2.3.7' }));
    }

    if (req.method === 'GET' && path === '/oms/eligibility') {
      var postalCode = parsed.query.postalCode || '';
      var offer = (parsed.query.offer || '').toUpperCase();
      if (!/^\d{5}$/.test(postalCode)) { return fault(res, 400, 'postalCode invalide'); }
      var eligible = offer.indexOf('MOBILE') === 0 ||
        (offer.indexOf('FIBRE') === 0 && FIBRE_DEPARTMENTS.indexOf(postalCode.substring(0, 2)) >= 0);
      return send(res, 200, xml.element('eligibility', { offer: offer, postalCode: postalCode, eligible: eligible }));
    }

    if (req.method === 'POST' && path === '/oms/orders') {
      return readForm(req, function (form) {
        if (!form.customerId || !form.offerCode || !/^\d{5}$/.test(form.postalCode || '')) {
          return fault(res, 400, 'customerId, offerCode et postalCode sont obligatoires');
        }
        store.create({ customerId: form.customerId, offerCode: form.offerCode.toUpperCase(),
          postalCode: form.postalCode }, function (err, order) {
          if (err) { return fault(res, 500, 'Erreur de stockage'); }
          send(res, 201, orderXml(order));
        });
      });
    }

    var match = path.match(/^\/oms\/orders\/([A-Z0-9-]+)$/);
    if (req.method === 'GET' && match) {
      return store.get(match[1], function (err, order) {
        if (!order) { return fault(res, 404, 'Commande inconnue'); }
        send(res, 200, orderXml(order));
      });
    }

    if (req.method === 'GET' && path === '/oms/orders') {
      if (!parsed.query.customerId) { return fault(res, 400, 'customerId obligatoire'); }
      return store.findByCustomer(parsed.query.customerId, function (err, orders) {
        send(res, 200, '<orders count="' + orders.length + '">' + orders.map(orderXml).join('') + '</orders>');
      });
    }

    fault(res, 404, 'Ressource inconnue');
  };
}

module.exports = createApp;
