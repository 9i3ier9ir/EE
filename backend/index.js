const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const url = require('url');

const DATA_DIR = path.resolve(__dirname, 'backend-data');
const ACCOUNTS_FILE = path.join(DATA_DIR, 'accounts.json');
const PUBLIC_DIR = path.resolve(__dirname, 'public');
const PORT = process.env.PORT ? parseInt(process.env.PORT, 10) : 5000;

let accounts = { accounts: [] };
let tokens = new Map();
let serverPlayers = new Map();

function ensureDataDir() {
  if (!fs.existsSync(DATA_DIR)) {
    fs.mkdirSync(DATA_DIR, { recursive: true });
  }
}

function loadAccounts() {
  ensureDataDir();
  if (fs.existsSync(ACCOUNTS_FILE)) {
    try {
      accounts = JSON.parse(fs.readFileSync(ACCOUNTS_FILE, 'utf8'));
      if (!accounts.accounts) {
        accounts = { accounts: [] };
      }
    } catch (e) {
      console.error('Failed to load accounts.json:', e);
      accounts = { accounts: [] };
    }
  }
}

function saveAccounts() {
  ensureDataDir();
  fs.writeFileSync(ACCOUNTS_FILE, JSON.stringify(accounts, null, 2), 'utf8');
}

function hashPassword(password, salt) {
  return crypto.pbkdf2Sync(password, salt, 100000, 32, 'sha256').toString('hex');
}

function generateToken() {
  return crypto.randomBytes(32).toString('hex');
}

function findAccount(username) {
  return accounts.accounts.find(acc => acc.username.toLowerCase() === username.toLowerCase());
}

function createAccount(username, password) {
  if (!username || !password) {
    return { error: 'username and password are required' };
  }
  if (findAccount(username)) {
    return { error: 'username already exists' };
  }
  const salt = crypto.randomBytes(16).toString('hex');
  accounts.accounts.push({
    username,
    passwordHash: hashPassword(password, salt),
    salt,
    friends: [],
    incomingRequests: [],
    messages: []
  });
  saveAccounts();
  return { success: true };
}

function checkLogin(username, password) {
  const account = findAccount(username);
  if (!account) {
    return { error: 'invalid credentials' };
  }
  const hashed = hashPassword(password, account.salt);
  if (hashed !== account.passwordHash) {
    return { error: 'invalid credentials' };
  }
  const token = generateToken();
  tokens.set(token, account.username);
  return { token, username: account.username };
}

function authenticateToken(req) {
  const header = req.headers.authorization;
  if (!header || !header.startsWith('Bearer ')) {
    return null;
  }
  const token = header.substring(7);
  return tokens.get(token) || null;
}

function getAccountByUsername(username) {
  return accounts.accounts.find(acc => acc.username.toLowerCase() === username.toLowerCase());
}

function sendJson(res, status, data) {
  const json = JSON.stringify(data);
  res.writeHead(status, {
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(json, 'utf8')
  });
  res.end(json);
}

function serveStaticFile(req, res) {
  let filePath = path.join(PUBLIC_DIR, req.url === '/' ? 'index.html' : req.url);
  filePath = path.normalize(filePath);
  if (!filePath.startsWith(PUBLIC_DIR)) {
    res.writeHead(403);
    return res.end('Forbidden');
  }
  fs.stat(filePath, (err, stats) => {
    if (err || !stats.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      return res.end('Not Found');
    }
    const ext = path.extname(filePath);
    let contentType = 'application/octet-stream';
    if (ext === '.html') contentType = 'text/html; charset=utf-8';
    else if (ext === '.js') contentType = 'application/javascript';
    else if (ext === '.css') contentType = 'text/css';
    else if (ext === '.png') contentType = 'image/png';
    else if (ext === '.jpg' || ext === '.jpeg') contentType = 'image/jpeg';
    else if (ext === '.gif') contentType = 'image/gif';
    else if (ext === '.svg') contentType = 'image/svg+xml';
    else if (ext === '.json') contentType = 'application/json';
    res.writeHead(200, { 'Content-Type': contentType });
    fs.createReadStream(filePath).pipe(res);
  });
}

function parseRequestBody(req) {
  return new Promise((resolve, reject) => {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', () => {
      const ct = req.headers['content-type'] || '(none)';
      const cl = req.headers['content-length'] || '(none)';
      if (!body) {
        console.log(`[BODY] empty (Content-Type: ${ct} Content-Length: ${cl})`);
        return resolve({});
      }
      try {
        const snippet = body.length > 200 ? body.substring(0, 200) + '... (truncated)' : body;
        console.log(`[BODY] Content-Type: ${ct} Content-Length: ${cl} Raw: ${snippet}`);
        resolve(JSON.parse(body));
      } catch (e) {
        console.log(`[BODY] Failed to parse JSON, raw body: ${body}`);
        reject(e);
      }
    });
    req.on('error', reject);
  });
}

async function handleRequest(req, res) {
  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type, Authorization'
    });
    return res.end();
  }

  const reqUrl = new url.URL(req.url, `http://${req.headers.host}`);
  const pathName = reqUrl.pathname;

  // Debug logging for incoming requests
  console.log(`[REQUEST] ${req.method} ${pathName} - Host: ${req.headers.host} Origin: ${req.headers.origin || 'none'} Authorization: ${req.headers.authorization || 'none'}`);

  // Lightweight debug beacon endpoint: /_dbg?m=message
  if(pathName === '/_dbg') {
    const m = reqUrl.searchParams.get('m') || '(none)';
    console.log(`[DBG BEACON] ${req.method} ${pathName} msg=${m} Remote: ${req.socket.remoteAddress}`);
    res.writeHead(204, { 'Content-Type': 'text/plain' });
    return res.end();
  }

  try {
    if (pathName === '/status' && req.method === 'GET') {
      return sendJson(res, 200, { ok: true, version: '0.1.0' });
    }

    if (!pathName.startsWith('/api/')) {
      return serveStaticFile(req, res);
    }

    const apiPath = pathName.substring(4);

    if (apiPath === '/signup' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const result = createAccount(body.username, body.password);
      return result.error ? sendJson(res, 400, { error: result.error }) : sendJson(res, 200, { ok: true });
    }

    if (apiPath === '/login' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const result = checkLogin(body.username, body.password);
      return result.error ? sendJson(res, 401, { error: result.error }) : sendJson(res, 200, result);
    }

    const username = authenticateToken(req);
    if (!username) {
      return sendJson(res, 401, { error: 'authentication required' });
    }

    const account = getAccountByUsername(username);
    if (!account) {
      return sendJson(res, 403, { error: 'invalid session' });
    }

    if (apiPath === '/friends/list' && req.method === 'GET') {
      return sendJson(res, 200, {
        username: account.username,
        friends: account.friends,
        incomingRequests: account.incomingRequests
      });
    }

    if (apiPath === '/friends/request' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const target = body.username;
      if (!target) {
        return sendJson(res, 400, { error: 'target username required' });
      }
      if (target.toLowerCase() === account.username.toLowerCase()) {
        return sendJson(res, 400, { error: 'cannot request yourself' });
      }
      const targetAccount = getAccountByUsername(target);
      if (!targetAccount) {
        return sendJson(res, 404, { error: 'target account not found' });
      }
      if (targetAccount.friends.includes(account.username)) {
        return sendJson(res, 400, { error: 'already friends' });
      }
      if (targetAccount.incomingRequests.includes(account.username)) {
        return sendJson(res, 400, { error: 'already requested' });
      }
      targetAccount.incomingRequests.push(account.username);
      saveAccounts();
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath === '/friends/respond' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const target = body.username;
      const accept = body.accept === true;
      if (!target) {
        return sendJson(res, 400, { error: 'target username required' });
      }
      const targetAccount = getAccountByUsername(target);
      if (!targetAccount) {
        return sendJson(res, 404, { error: 'target account not found' });
      }
      const requestIndex = account.incomingRequests.indexOf(targetAccount.username);
      if (requestIndex === -1) {
        return sendJson(res, 400, { error: 'no pending request from target' });
      }
      account.incomingRequests.splice(requestIndex, 1);
      if (accept) {
        if (!account.friends.includes(targetAccount.username)) {
          account.friends.push(targetAccount.username);
        }
        if (!targetAccount.friends.includes(account.username)) {
          targetAccount.friends.push(account.username);
        }
      }
      saveAccounts();
      return sendJson(res, 200, { ok: true, accepted: accept });
    }

    if (apiPath === '/friends/remove' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const target = body.username;
      if (!target) {
        return sendJson(res, 400, { error: 'target username required' });
      }
      const targetAccount = getAccountByUsername(target);
      if (!targetAccount) {
        return sendJson(res, 404, { error: 'target account not found' });
      }
      account.friends = account.friends.filter(name => name.toLowerCase() !== targetAccount.username.toLowerCase());
      targetAccount.friends = targetAccount.friends.filter(name => name.toLowerCase() !== account.username.toLowerCase());
      saveAccounts();
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath.startsWith('/messages/') && req.method === 'POST') {
      const friendName = apiPath.substring(10);
      if (!friendName) {
        return sendJson(res, 400, { error: 'friend username required' });
      }
      const body = await parseRequestBody(req);
      const message = body.message;
      if (!message) {
        return sendJson(res, 400, { error: 'message required' });
      }
      const friendAccount = getAccountByUsername(friendName);
      if (!friendAccount) {
        return sendJson(res, 404, { error: 'friend not found' });
      }
      if (!account.friends.includes(friendName)) {
        return sendJson(res, 403, { error: 'not friends with this user' });
      }
      const msg = {
        from: account.username,
        to: friendName,
        text: message,
        timestamp: Date.now()
      };
      if (!account.messages) account.messages = [];
      if (!friendAccount.messages) friendAccount.messages = [];
      account.messages.push(msg);
      friendAccount.messages.push(msg);
      saveAccounts();
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath.startsWith('/messages/') && req.method === 'GET') {
      const friendName = apiPath.substring(10);
      if (!friendName) {
        return sendJson(res, 400, { error: 'friend username required' });
      }
      const friendAccount = getAccountByUsername(friendName);
      if (!friendAccount) {
        return sendJson(res, 404, { error: 'friend not found' });
      }
      if (!account.friends.includes(friendName)) {
        return sendJson(res, 403, { error: 'not friends with this user' });
      }
      const messages = (account.messages || [])
        .filter(m => (m.from === account.username && m.to === friendName) || (m.from === friendName && m.to === account.username))
        .sort((a, b) => a.timestamp - b.timestamp);
      return sendJson(res, 200, { messages });
    }

    if (apiPath === '/server/join' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const serverName = body.server;
      const x = body.x || 0;
      const y = body.y || 0;
      const z = body.z || 0;
      if (!serverName) {
        return sendJson(res, 400, { error: 'server name required' });
      }
      if (!serverPlayers.has(serverName)) {
        serverPlayers.set(serverName, []);
      }
      const players = serverPlayers.get(serverName);
      const existingIdx = players.findIndex(p => p.username === account.username);
      if (existingIdx !== -1) {
        players[existingIdx] = { username: account.username, x, y, z, timestamp: Date.now() };
      } else {
        players.push({ username: account.username, x, y, z, timestamp: Date.now() });
      }
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath === '/server/leave' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const serverName = body.server;
      if (!serverName) {
        return sendJson(res, 400, { error: 'server name required' });
      }
      if (serverPlayers.has(serverName)) {
        const players = serverPlayers.get(serverName);
        const idx = players.findIndex(p => p.username === account.username);
        if (idx !== -1) {
          players.splice(idx, 1);
        }
      }
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath === '/nearby' && req.method === 'POST') {
      const body = await parseRequestBody(req);
      const serverName = body.server;
      const x = body.x || 0;
      const y = body.y || 0;
      const z = body.z || 0;
      const range = body.range || 64;
      if (!serverName) {
        return sendJson(res, 400, { error: 'server name required' });
      }
      const nearby = [];
      if (serverPlayers.has(serverName)) {
        const players = serverPlayers.get(serverName);
        for (let p of players) {
          if (p.username === account.username) continue;
          const dist = Math.sqrt((p.x - x) ** 2 + (p.y - y) ** 2 + (p.z - z) ** 2);
          if (dist <= range) {
            nearby.push({ username: p.username, distance: Math.round(dist) });
          }
        }
      }
      return sendJson(res, 200, { nearby });
    }

    if (apiPath.startsWith('/proximity-message/') && req.method === 'POST') {
      const targetName = apiPath.substring(19);
      if (!targetName) {
        return sendJson(res, 400, { error: 'target username required' });
      }
      const body = await parseRequestBody(req);
      const message = body.message;
      if (!message) {
        return sendJson(res, 400, { error: 'message required' });
      }
      const targetAccount = getAccountByUsername(targetName);
      if (!targetAccount) {
        return sendJson(res, 404, { error: 'target not found' });
      }
      const msg = {
        from: account.username,
        to: targetName,
        text: message,
        timestamp: Date.now(),
        isProximity: true
      };
      if (!account.messages) account.messages = [];
      if (!targetAccount.messages) targetAccount.messages = [];
      account.messages.push(msg);
      targetAccount.messages.push(msg);
      saveAccounts();
      return sendJson(res, 200, { ok: true });
    }

    if (apiPath === '/server/cleanup' && req.method === 'POST') {
      const now = Date.now();
      const timeout = 30000;
      for (let [serverName, players] of serverPlayers.entries()) {
        const active = players.filter(p => (now - p.timestamp) < timeout);
        if (active.length === 0) {
          serverPlayers.delete(serverName);
        } else {
          serverPlayers.set(serverName, active);
        }
      }
      return sendJson(res, 200, { ok: true });
    }

    sendJson(res, 404, { error: 'unknown endpoint' });
  } catch (error) {
    console.error('Request failed:', error);
    sendJson(res, 500, { error: 'server error' });
  }
}

loadAccounts();

const server = http.createServer(handleRequest);
server.listen(PORT, () => {
  console.log(`Eaglercraft auth backend listening on http://127.0.0.1:${PORT}`);
});
