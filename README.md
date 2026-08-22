# 🛒 SajhaStock

**AI Agent-to-Agent Group Buying Platform for Small Retailers**

SajhaStock lets small retailers (kirana stores) place restocking orders by **voice or text**,
automatically **pools** matching orders from nearby shops through **AI agent-to-agent
negotiation**, unlocks **wholesale bulk-discount pricing**, and coordinates **UPI split payments**
(via Razorpay) and consolidated delivery — all **without requiring any formal credit history**,
using a fulfilment-based trust score instead.

> Full-stack: **React + Tailwind** frontend · **Spring Boot 3 (Java 21)** backend · **PostgreSQL** · **Razorpay UPI** · one-command **Docker Compose**.

---

## ✨ Why it's interesting

The novel core is a **marketplace of software agents**:

- Each **shop** submits an order in natural language. A rule-based NLP parser turns
  `"50kg cheeni aur 20L tel"` into structured order lines.
- Orders for the same product from shops within a geographic radius are **pooled** in real time.
- Once a pool crosses its discount threshold, a **buying agent** negotiates on the pool's behalf
  against **multiple competing wholesaler agents**, each with its own pricing and negotiation
  *persona*. The engine plays out an iterative offer / counter-offer transcript and **awards the
  pool to the best settled price**.
- Every shop then pays **its own split** of one consolidated invoice over **UPI**.

The negotiation engine is a **pure, deterministic, unit-tested function** of pooled volume,
collective trust, delivery lead time, payment terms and wholesaler persona — so pricing behaviour
is reproducible and explainable (each turn carries a human-readable rationale).

---

## 🚀 Quick start (one command)

**Prerequisites:** [Docker Desktop](https://www.docker.com/products/docker-desktop/) (that's it — no Java/Node/Postgres needed).

```bash
git clone <your-repo-url> sajhastock
cd sajhastock
docker compose up --build
```

Then open:

| Service    | URL                              |
|------------|----------------------------------|
| Frontend   | http://localhost:3000            |
| Backend API| http://localhost:8080/api        |
| Health     | http://localhost:8080/actuator/health |

The database is seeded automatically on first boot with a product catalog, three wholesalers,
five shops (varied trust tiers), and sample orders — including one pool that has **already been
negotiated and invoiced**, so every screen is populated immediately.

### Demo logins

| Role            | Email                        | Password      |
|-----------------|------------------------------|---------------|
| Shop owner      | `anand@sajhastock.in`        | `shop123`     |
| Shop owner      | `gupta@sajhastock.in`        | `shop123`     |
| Wholesaler      | `mahalaxmi@sajhastock.in`    | `whole123`    |
| Administrator   | `admin@sajhastock.in`        | `admin123`    |
| Delivery partner| `delivery@sajhastock.in`     | `delivery123` |

### Try the full flow

1. Log in as **anand@sajhastock.in** → see the dashboard with savings + trust tier.
2. **New Order** → type or say `"40kg sugar"` → it pools with other shops.
3. **Pools** → open the Sugar pool → hit **⚡ Run agent negotiation** (or view the already-awarded deal) → read the **agent-to-agent transcript**.
4. **Payments** → pay your split over UPI (mock mode auto-confirms; live mode opens Razorpay Checkout).
5. Log in as **admin** → **Analytics** → charts for savings, trust distribution and regional demand.

---

## 💳 Razorpay payments (mock vs live)

Payments run in **MOCK mode** by default — the entire split-payment flow is demonstrable with no
live gateway. To enable **live UPI collect** via Razorpay:

1. Copy `.env.example` to `.env`.
2. Add your Razorpay **TEST** `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET`.
3. `docker compose up --build`.

The backend then creates real Razorpay Orders, and the frontend opens **Razorpay Checkout**; the
resulting signature is **verified server-side** (`Utils.verifyPaymentSignature`). A webhook
endpoint (`POST /api/payments/webhook`) with signature verification is included for reconciliation.

---

## 🏗️ Architecture

```
┌────────────────────────────────────────────────────────────────────────┐
│  React + Tailwind (Vite)          served by nginx, proxies /api → backend │
└───────────────┬──────────────────────────────────────────────────────────┘
                │  REST + JWT (Bearer)
┌───────────────▼──────────────────────────────────────────────────────────┐
│  Spring Boot 3 (Java 21)                                                   │
│  Security (JWT) → Controllers → Services → Repositories (Spring Data JPA)  │
│                                                                            │
│  Order Intake ─▶ Pooling ─▶ Negotiation Engine ─▶ Invoicing ─▶ Payments    │
│                      │              │                             (Razorpay)│
│                 Trust Scoring   Notifications      Delivery Coordination     │
└───────────────┬──────────────────────────────────────────────────────────┘
                │  JDBC
        ┌───────▼────────┐
        │   PostgreSQL   │
        └────────────────┘
```

### Modules → spec mapping

| Spec module | Where it lives |
|---|---|
| Auth & role-based access (JWT) | `security/`, `AuthService`, `SecurityConfig` |
| Shop profiles | `Shop`, `AuthService` |
| Voice & text order intake | `NlpOrderParser`, `OrderService` |
| Agent-to-agent pooling & negotiation | `PoolingService`, **`NegotiationEngine`**, `NegotiationService` |
| Trust scoring (no credit bureau) | `TrustScoreService`, `TrustScoreEvent` |
| Split invoicing & UPI payments | `InvoiceService`, **`PaymentService`** (Razorpay) |
| Delivery coordination | `DeliveryService` |
| Notifications (WhatsApp/voice simulated) | `NotificationService` |
| Analytics & dashboards | `AnalyticsService` |

---

## 🧱 Tech stack

**Backend:** Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA / Hibernate, JJWT,
Razorpay Java SDK, PostgreSQL (H2 for tests), Maven, JUnit 5.

**Frontend:** React 18, Vite, React Router, Axios, Tailwind CSS, Chart.js.

**Infra:** Docker & Docker Compose, nginx.

---

## 🧑‍💻 Local development (without Docker)

**Backend** (needs JDK 21 + a local PostgreSQL, or point `DB_URL` at one):

```bash
cd backend
DB_URL=jdbc:postgresql://localhost:5432/sajhastock \
DB_USERNAME=sajhastock DB_PASSWORD=sajhastock \
mvn spring-boot:run
```

**Frontend** (needs Node 20+):

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173, proxies /api to :8080
```

---

## 🧪 Tests

```bash
cd backend
mvn test
```

- `NegotiationEngineTest` — deterministic unit tests for the pricing engine (volume, trust,
  timeline, persona effects, stock limits, discount cap).
- `SajhaStockApplicationTests` — Spring context loads on H2 (verifies wiring, security, JPA).

---

## 📚 Key API endpoints

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Auth (returns JWT) |
| POST | `/api/orders/voice/preview` | Parse a voice/vernacular transcript |
| POST | `/api/orders/voice`, `/api/orders/text` | Create order(s) → auto-pool |
| GET  | `/api/pools`, `/api/pools/{id}` | Pools + members + progress |
| GET  | `/api/pools/{id}/negotiations` | Full negotiation transcripts |
| POST | `/api/pools/{id}/negotiate` | Run agent-to-agent negotiation |
| GET  | `/api/trust/me` | Fulfilment-based trust profile |
| POST | `/api/payments/checkout/{invoiceLineId}` | Start UPI/ Razorpay checkout for a split |
| POST | `/api/payments/verify` | Verify Razorpay signature server-side |
| GET  | `/api/analytics/platform` | Platform analytics (admin/wholesaler) |

All non-auth endpoints require `Authorization: Bearer <token>`.

---

## 📁 Project structure

```
SajhaStock/
├── docker-compose.yml
├── .env.example
├── backend/                 # Spring Boot API
│   ├── Dockerfile
│   └── src/main/java/com/sajhastock/
│       ├── config/          # security, CORS, JPA auditing
│       ├── security/        # JWT filter, user details
│       ├── entity/          # JPA entities
│       ├── repository/      # Spring Data repositories
│       ├── dto/             # request/response records
│       ├── service/         # business logic + NegotiationEngine
│       ├── controller/      # REST controllers
│       └── bootstrap/       # demo data seeder
└── frontend/                # React + Tailwind (Vite)
    ├── Dockerfile
    ├── nginx.conf
    └── src/
        ├── api/             # axios client
        ├── context/         # auth context
        ├── components/      # UI kit, layout
        └── pages/           # dashboards, order intake, pools, payments…
```

---

## 🗺️ Roadmap (beyond this build)

- Real speech-to-text + vernacular NER for voice intake
- Live WhatsApp Business API / FCM notification delivery
- WebSocket live updates for pool/negotiation status
- Route-optimised delivery assignment
- Wholesaler self-service catalog management UI

---

Built as a full-stack demonstration of an original idea — pooled procurement for the last mile of
Indian retail. Contributions and feedback welcome.
