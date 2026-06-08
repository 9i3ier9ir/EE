# Eaglercraft External Node.js Backend

This is an external backend service for auth and friend operations. It also serves the compiled Eaglercraft HTML client.

## Installation & Run

1. Install Node.js if needed.
2. Start the server:

```bash
cd /workspaces/EE/backend
npm install
npm start
```

The server listens on `http://127.0.0.1:5000` by default. Set `PORT=3000` to change.

## Setup

1. Compile your Eaglercraft client to HTML.
2. Copy the generated HTML files to the `backend/public/` directory.
3. Place your main HTML file as `backend/public/index.html`.
4. Start the backend — it will serve both the client and API endpoints.

```
backend/
  public/
    index.html (your compiled client)
    classes.js
    assets/
    ...
  index.js
  package.json
```

## API Endpoints

All API calls are prefixed with `/api/`:

### Authentication
- `POST /api/signup` — Create account
  - Body: `{ "username": "string", "password": "string" }`
  - Returns: `{ "ok": true }` or error

- `POST /api/login` — Login and get token
  - Body: `{ "username": "string", "password": "string" }`
  - Returns: `{ "token": "string", "username": "string" }` or error

### Friends (require auth token)
- `GET /api/friends/list` — Get friends and pending requests
  - Header: `Authorization: Bearer <token>`
  - Returns: `{ "username": "string", "friends": [...], "incomingRequests": [...] }`

- `POST /api/friends/request` — Send friend request
  - Header: `Authorization: Bearer <token>`
  - Body: `{ "username": "target_username" }`
  - Returns: `{ "ok": true }` or error

- `POST /api/friends/respond` — Accept or deny friend request
  - Header: `Authorization: Bearer <token>`
  - Body: `{ "username": "requester_username", "accept": true/false }`
  - Returns: `{ "ok": true, "accepted": boolean }` or error

- `POST /api/friends/remove` — Remove a friend
  - Header: `Authorization: Bearer <token>`
  - Body: `{ "username": "friend_username" }`
  - Returns: `{ "ok": true }` or error

### Messaging (require auth token)
- `GET /api/messages/{friend_username}` — Get message history with friend
  - Header: `Authorization: Bearer <token>`
  - Returns: `{ "messages": [ { "from": "string", "to": "string", "text": "string", "timestamp": number }, ... ] }`

- `POST /api/messages/{friend_username}` — Send message to friend
  - Header: `Authorization: Bearer <token>`
  - Body: `{ "message": "string" }`
  - Returns: `{ "ok": true }` or error

## Static Files

Any file not matching an API endpoint is served from the `backend/public/` directory:

- `/` → `backend/public/index.html`
- `/classes.js` → `backend/public/classes.js`
- `/assets/...` → `backend/public/assets/...`

## Accounts Storage

The backend stores all accounts in `backend/backend-data/accounts.json`:
- Passwords are hashed with PBKDF2 (100,000 iterations)
- Each account stores username, password hash, salt, friends list, incoming requests, and message history
- Changes are saved immediately to disk
- Messages are stored persistently and preserved between sessions

## Client Features

The Eaglercraft client includes:
- **Backend Login Screen** — Sign up or login with username/password
- **Friends List GUI** — View friends, incoming requests, add/remove/accept/deny
 - **Direct Messages** — Send and receive messages from friends with persistent history
- **Chat Selection** — Select which friend to chat with
- **Token-based Sessions** — Sessions persist across reconnections
- **Real-time Status** — Visual feedback for all friend operations and messages
- **Message Auto-refresh** — Chat screen refreshes every 2 seconds to get new messages
