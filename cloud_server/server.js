// EventManager - Cloud REST Web Service API Server (Node.js)
const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 3000;
const DB_FILE = path.join(__dirname, 'cloud_db.json');
const USER_APP_DATA_FILE = path.join(__dirname, '..', 'user_hybrid_app', 'events_data.js');
const ASSETS_DATA_FILE = path.join(__dirname, '..', 'app', 'src', 'main', 'assets', 'user_hybrid_app', 'events_data.js');

let eventsData = [];

// Load initial cloud database if exists
if (fs.existsSync(DB_FILE)) {
  try {
    eventsData = JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
    console.log(`[Cloud Server] Loaded ${eventsData.length} events from local cloud_db.json`);
  } catch (e) {
    console.error('[Cloud Server] Error reading cloud_db.json:', e);
  }
}

const server = http.createServer((req, res) => {
  // CORS Headers allowing cross-origin requests from User Hybrid App
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') {
    res.writeHead(204);
    res.end();
    return;
  }

  if (req.url.startsWith('/api/events')) {
    if (req.method === 'GET') {
      // Reload DB file if modified
      if (fs.existsSync(DB_FILE)) {
        try {
          eventsData = JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
        } catch (e) {}
      }
      res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify(eventsData));
    } else if (req.method === 'POST' || req.method === 'PUT') {
      let chunks = [];
      req.on('data', chunk => chunks.push(chunk));
      req.on('end', () => {
        try {
          const body = Buffer.concat(chunks).toString('utf8');
          const parsed = JSON.parse(body);
          eventsData = Array.isArray(parsed) ? parsed : [parsed];

          // 1. Save to cloud_db.json
          fs.writeFileSync(DB_FILE, JSON.stringify(eventsData, null, 2), 'utf8');

          // 2. Sync to user_hybrid_app/events_data.js
          const jsContent = 'window.SYNCED_CLOUD_EVENTS = ' + JSON.stringify(eventsData, null, 2) + ';';
          fs.writeFileSync(USER_APP_DATA_FILE, jsContent, 'utf8');
          if (fs.existsSync(path.dirname(ASSETS_DATA_FILE))) {
            fs.writeFileSync(ASSETS_DATA_FILE, jsContent, 'utf8');
          }

          console.log(`[Cloud Web Service] Successfully updated Cloud Database with ${eventsData.length} events.`);
          res.writeHead(200, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ status: 'success', count: eventsData.length }));
        } catch (err) {
          console.error('[Cloud Server] Error processing payload:', err);
          res.writeHead(400, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ error: err.message }));
        }
      });
    }
  } else {
    res.writeHead(404);
    res.end('Not Found');
  }
});

server.listen(PORT, () => {
  console.log(`=======================================================`);
  console.log(`🚀 EventManager Cloud REST API Service is Running!`);
  console.log(`📍 Endpoint for User App:  http://localhost:${PORT}/api/events`);
  console.log(`📍 Endpoint for Android:   http://10.0.2.2:${PORT}/api/events`);
  console.log(`=======================================================`);
});
