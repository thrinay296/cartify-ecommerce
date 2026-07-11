# Cartify

A full-stack e-commerce app built with a deliberately plain frontend (no React, no build step) and a Node.js/Express + MongoDB backend.

**Live demo:** [cartify-demo.netlify.app](https://cartify-demo.netlify.app)

## Why I Built This

I wanted to build a full e-commerce app without leaning on a frontend framework, 
mainly to prove to myself I understood what React abstracts away — routing, 
state, and DOM updates, all done by hand across multiple HTML pages. The 
backend uses a Mongo document structure instead of relational tables on 
purpose too: order items, status history, and payment info are all embedded 
directly in each order document, so fetching a full order is a single query 
instead of several joins.

Biggest challenge was getting CORS right between two genuinely separate 
servers — the frontend and backend don't share an origin even in production, 
since one's on Netlify and the other's on Render. Took some real debugging 
to get the allowed-origins list correct across localhost and both deployed URLs.

## Tech Stack

- **Frontend:** HTML, CSS, vanilla JavaScript (multi-page, no framework, no build tooling)
- **Backend:** Node.js, Express
- **Database:** MongoDB (Atlas)
- **Auth:** JWT + bcryptjs

## Features

- Product catalog with category filters, search, and sorting
- Product detail pages with star ratings and customer reviews
- Cart persisted in `localStorage` (survives reloads, no login required to browse/add to cart)
- Full checkout flow with shipping address, coupon codes, and order placement
- Order history with return requests
- Admin dashboard: manage products & categories, view/update order status, approve/reject returns

## Project Structure

```
cartify/
├── backend/          Express REST API
│   ├── models/        Mongoose schemas
│   ├── routes/        Route definitions
│   ├── controllers/   Business logic
│   ├── middleware/    JWT auth + admin role check
│   └── server.js
└── frontend/          Static HTML/CSS/JS (no build step)
    ├── admin/          Admin pages
    └── assets/
        ├── css/
        └── js/
```

## Running Locally

You need two things running at once, in two terminals.

### 1. Backend

```bash
cd backend
npm install
cp .env.example .env
```

Edit `.env`:
```
MONGODB_URI=your_mongodb_atlas_connection_string
JWT_SECRET=any_long_random_string
PORT=5000
FRONTEND_URL=http://localhost:5500
```

Then:
```bash
npm run dev
```

The API runs at `http://localhost:5000`.

### 2. Frontend

In a separate terminal:
```bash
cd frontend
npx serve . -l 5500
```
(or use VS Code's "Live Server" extension pointed at the `frontend` folder — just make sure it runs on port 5500, since that's what the backend's CORS is set to allow. If you use a different port, update `FRONTEND_URL` in `backend/.env` to match.)

Open `http://localhost:5500/index.html` in your browser.

## Creating an Admin Account

There's no admin signup form on purpose. Register a normal account through the site, then manually flip its role in MongoDB:

```js
// In MongoDB Atlas's "Browse Collections" or via mongosh:
db.users.updateOne(
  { email: "you@example.com" },
  { $set: { role: "admin" } }
)
```

Then log in at `/admin/login.html` with that account.

## Deployment

- **Frontend:** GitHub Pages or Netlify (static hosting)
- **Backend:** Render (free tier — note: it spins down after ~15 min idle, so the first request after a while may take 30-60 seconds to wake up)
- **Database:** MongoDB Atlas free tier

Before deploying, update:
1. `frontend/assets/js/api.js` → set `DEPLOYED_API_URL` to your live Render URL
2. `backend/server.js` (or `.env`'s `FRONTEND_URL`) → set it to your deployed frontend URL, so CORS allows it
3. Set `MONGODB_URI` and `JWT_SECRET` as environment variables in Render's dashboard (don't commit `.env`)

## API Overview

| Method | Endpoint | Auth |
|---|---|---|
| POST | `/api/auth/register` | — |
| POST | `/api/auth/login` | — |
| GET | `/api/products` | — |
| GET | `/api/products/:id` | — |
| POST/PUT/DELETE | `/api/products` | Admin |
| GET | `/api/categories` | — |
| POST/PUT/DELETE | `/api/categories` | Admin |
| POST | `/api/orders` | User |
| GET | `/api/orders/mine` | User |
| GET | `/api/orders` | Admin |
| PUT | `/api/orders/:id/status` | Admin |
| POST | `/api/coupons/validate` | User |
| POST | `/api/returns` | User |
| GET/PUT | `/api/returns` | Admin |
| GET/POST/DELETE | `/api/reviews` | Mixed |

## License

MIT — free to use for learning or as a portfolio piece.
