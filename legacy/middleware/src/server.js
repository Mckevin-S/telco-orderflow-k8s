'use strict';

var http = require('http');
var path = require('path');
var createApp = require('./app');
var FileStore = require('./store');

var port = parseInt(process.env.PORT || '8090', 10);
var dataFile = process.env.OMS_DATA_FILE || path.join(__dirname, '..', 'data', 'orders.json');

http.createServer(createApp(new FileStore(dataFile))).listen(port, function () {
  console.log('legacy-oms 2.3.7 à l\'écoute sur le port ' + port);
});
