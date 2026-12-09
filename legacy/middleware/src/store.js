'use strict';

var fs = require('fs');
var crypto = require('crypto');

// Stockage dans un fichier JSON : pas de transaction, pas de concurrence. C'est la dette technique
// que la migration vers order-service (PostgreSQL) supprime.
function FileStore(path) {
  this.path = path;
  this.orders = {};
  if (path && fs.existsSync(path)) {
    this.orders = JSON.parse(fs.readFileSync(path, 'utf8'));
  }
}

FileStore.prototype.flush = function (callback) {
  if (!this.path) { return callback(null); }
  fs.writeFile(this.path, JSON.stringify(this.orders, null, 2), callback);
};

FileStore.prototype.create = function (order, callback) {
  var id = 'OMS-' + crypto.randomBytes(4).toString('hex').toUpperCase();
  var record = Object.assign({ id: id, status: 'RECEIVED', createdAt: new Date().toISOString() }, order);
  this.orders[id] = record;
  this.flush(function (err) { callback(err, record); });
};

FileStore.prototype.get = function (id, callback) {
  var self = this;
  setImmediate(function () { callback(null, self.orders[id] || null); });
};

FileStore.prototype.findByCustomer = function (customerId, callback) {
  var self = this;
  setImmediate(function () {
    callback(null, Object.keys(self.orders)
      .map(function (k) { return self.orders[k]; })
      .filter(function (o) { return o.customerId === customerId; }));
  });
};

module.exports = FileStore;
