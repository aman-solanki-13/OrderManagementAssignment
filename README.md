# Office Inventory Order Management

Simple portal for office supply requests: Creators draft/submit orders; Purchasers complete, reject, or return them.

## Stack

- **Backend:** Spring Boot 3 (Java 17), Spring Security + JWT, JPA, H2 file DB — port **8081**
- **Frontend:** React + Vite + Tailwind CSS — port **3000**

## Run

```bash
# Terminal 1 — backend
cd backend
./mvnw spring-boot:run

# Terminal 2 — frontend
cd frontend
npm install
npm run dev
```

Open http://localhost:3000

## Seed users

| Username     | Password | Role      |
|--------------|----------|-----------|
| creator1     | password | CREATOR   |
| purchaser1   | password | PURCHASER |

Catalog items (A4 Paper, Pens, Sticky Notes, etc.) are seeded on first start.

## Roles & flow

1. **Creator** creates a draft (items + qty + expiry), edits while `DRAFT` or `RETURNED`, then submits.
2. On submit, no other `SUBMITTED` / `RETURNED` order may contain the same catalog items. After `COMPLETED` or `REJECTED`, those items can be ordered again.
3. **Purchaser** sees non-draft orders. For `SUBMITTED`:
   - **Complete** — requires transaction reference
   - **Reject** — requires a note
   - **Return** — sends back to creator with a note (creator amends and resubmits)

Expired orders cannot be submitted or completed.

## Smoke-test checklist

- [ ] Login as `creator1` / `password`
- [ ] Create request with 2 items, save draft, see it in list as DRAFT
- [ ] Submit request → status SUBMITTED
- [ ] Login as `purchaser1`, open the request
- [ ] Return with a note → creator can edit and resubmit
- [ ] Create second order sharing an item with an active submitted/returned order → submit should fail with conflict
- [ ] Complete an order with txn ref → COMPLETED; same item can be used on a new order
- [ ] Change password page updates password successfully
- [ ] Backend on 8081, frontend on 3000

## API (brief)

- `POST /api/auth/login`
- `POST /api/auth/change-password`
- `GET /api/items`
- `GET|POST /api/orders`
- `GET|PUT /api/orders/{id}`
- `POST /api/orders/{id}/submit|complete|reject|return`
