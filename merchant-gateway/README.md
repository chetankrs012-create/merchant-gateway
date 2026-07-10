# merchant-gateway

A small Buy-Now-Pay-Later service. Merchants are onboarded and reviewed; approved
merchants can authorize "Pay in 3" payments, where a basket total is split into
three monthly installments.

## Running it

```bash
./gradlew bootRun        # starts on http://localhost:8080
./gradlew test           # runs the test suite
./demo.sh                # optional: replays the support tickets below via curl
```

H2 console (in-memory DB): http://localhost:8080/h2-console — JDBC URL `jdbc:h2:mem:merchantgw`, user `sa`, empty password.

## API overview

| Method | Path | Description |
|--------|------|-------------|
| POST | `/merchants` | Create a merchant (starts in `PENDING_REVIEW`) |
| POST | `/merchants/{id}/approve` | Risk team approves the merchant |
| POST | `/merchants/{id}/reject` | Risk team rejects the merchant |
| GET | `/merchants/{id}` | Fetch a merchant |
| POST | `/payments/authorize` | Authorize a Pay-in-3 payment. Requires `Idempotency-Key` header. |
| GET | `/payments` | List all authorizations |

## Your task

Three support tickets came in this week. Investigate each, find the root cause,
fix it, and be ready to explain **why** your fix is correct — including how it
behaves when this service runs as multiple instances behind a load balancer.

You may use any AI tools you like. Please keep the AI chat visible on your shared screen.

---

**Ticket #4711 — "Installments don't add up" (Merchant: Schuhhaus Weber)**
> Customer bought shoes for **89.99 EUR** with Pay in 3. Our reconciliation
> shows the three installments the customer was billed sum to a **different
> amount** than the basket total. Finance flags this as a discrepancy every
> month-end. Happens for many baskets, but not all of them.

**Ticket #4718 — "Unapproved merchant is live" (Internal, Risk team)**
> Merchant *Neuer Laden UG* submitted onboarding on Monday and is **still in
> review** — risk has neither approved nor rejected them. Yesterday they
> processed **14 live payments**. How is that possible? Please make sure only
> approved merchants can transact.

**Ticket #4723 — "Duplicate charges on retry" (Partner integration)**
> Our partner's checkout retries on network timeouts, always sending the same
> `Idempotency-Key` as documented. They report that **occasionally two
> authorizations** are created for a single purchase. We could not reproduce it
> in a quick manual test. Their retries can arrive nearly simultaneously.

---

*Hint on scope: the bugs are in this repository's application code, not in
Gradle, Spring, or H2 configuration.*
