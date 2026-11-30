// Tiruan server TV untuk mencoba tampilan di komputer. PIN: 123456. Data hanya di memori.
const http = require('http');
const fs = require('fs');
const path = require('path');

const web = path.join(__dirname, '../app/src/main/assets/web');
const pages = { '/': 'index.html', '/admin': 'admin.html', '/core.js': 'core.js' };
let config = 'null';

http.createServer((req, res) => {
  const send = (code, body, type = 'application/json') => {
    res.writeHead(code, { 'Content-Type': type + '; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(body);
  };
  if (req.url === '/api/status') {
    return send(200, JSON.stringify({ offset: 0, clockDoubt: false, url: 'http://localhost:8080/admin', qr: '', pin: '123456' }));
  }
  if (req.url === '/api/config' && req.method === 'GET') return send(200, config);
  if (req.url === '/api/config' && req.method === 'POST') {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    return req.on('end', () => {
      if (req.headers['x-pin'] !== '123456') return send(401, '{"error":"PIN salah"}');
      config = Buffer.concat(chunks).toString();
      send(200, '{}');
    });
  }
  const name = pages[req.url];
  if (!name) return send(404, '{"error":"Tidak ditemukan"}');
  send(200, fs.readFileSync(path.join(web, name)), name.endsWith('.js') ? 'application/javascript' : 'text/html');
}).listen(8080, '127.0.0.1', () => console.log('http://localhost:8080  (admin: /admin)'));
