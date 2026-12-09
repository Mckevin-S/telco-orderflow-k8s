'use strict';

// Sérialisation XML « maison », comme dans beaucoup d'applications des années 2010.
function escapeXml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function element(name, fields) {
  var body = Object.keys(fields)
    .filter(function (key) { return fields[key] !== undefined && fields[key] !== null; })
    .map(function (key) { return '<' + key + '>' + escapeXml(fields[key]) + '</' + key + '>'; })
    .join('');
  return '<' + name + '>' + body + '</' + name + '>';
}

function document(root) {
  return '<?xml version="1.0" encoding="UTF-8"?>' + root;
}

module.exports = { escapeXml: escapeXml, element: element, document: document };
