# Supplier Risk Scoring Engine

Scores federal contractors on supplier risk using public contract data from [USAspending.gov](https://www.usaspending.gov/). Built with Java, Spring Boot, Kafka and PostgreSQL, running in Docker Compose.

## How it works

```
USAspending API
      │  harvester fetches each watchlist vendor's largest awards (up to 1,000) active in the last 5 years
      ▼
award-ingestion-service ──► Kafka (raw-awards-topic) ──► award-processor-service
                                                              │  saves awards
                                                              │  scores vendors every hour
                                                              │  serves REST API + dashboard on port 8080
                                                              ▼
                                                         PostgreSQL
                                                  watchlist · awards · vendor_scores
```

- **Watchlist:** the vendors (by UEI, the federal Unique Entity Identifier) to score, like a company's own supplier list.
- **Scoring:** each vendor gets a 0–100 risk score, a tier (LOW / MEDIUM / HIGH) and plain-English reasons.

## Scoring model (v1)

| Signal | Measures | Risk rises when |
|---|---|---|
| Customer concentration (60%) | Share of dollars from the vendor's biggest agency | Above 30%, maximum at 90% |
| Growth (40%) | Dollars from awards started in the last 12 months compared with the prior 4-year average | Above 1.5×, maximum at 5× |

Vendors flagged as **dedicated operators** (national labs and other FFRDC / M&O contractors) are exempt from concentration risk, since serving one agency is their purpose. The rules live in `RiskScoringRules` and are unit tested.

## Run it

1. Copy `.env.example` to `.env` and fill in the values.
2. Start everything:
   ```bash
   docker compose up --build
   ```
3. Add vendors to the watchlist. Replace `<POSTGRES_USER>` with the value from your `.env`:
   ```bash
   docker exec -it postgres_db psql -U <POSTGRES_USER> -d awarddb -c "
   INSERT INTO watchlist (recipient_uei, vendor_name, dedicated_operator) VALUES
     ('JCBMLGPE6Z71', 'BOOZ ALLEN HAMILTON INC', false),
     ('N3PBJAVNKF61', 'CACI, INC. - FEDERAL', false),
     ('LUJEPCRRT377', 'NATIONAL TECHNOLOGY & ENGINEERING SOLUTIONS OF SANDIA, LLC', true)
   ON CONFLICT DO NOTHING;"
   ```
   Set `dedicated_operator = true` for FFRDC / M&O operators such as national labs.
4. Restart the harvester to fetch their awards right away:
   ```bash
   docker compose restart award-harvester-service
   ```
5. After the harvest finishes, restart the processor. Scores appear about 2 minutes later at http://localhost:8080/.
   ```bash
   docker compose restart award-processor-service
   ```

Run the unit tests:

```bash
cd award-processor-service && ./mvnw test -Dtest='RiskScoringRulesTest,VendorControllerTest' -Dsurefire.failIfNoSpecifiedTests=false
```

## Dashboard & API

**Dashboard** (http://localhost:8080/): a table of scored vendors with search and tier filters. Click a vendor to see its score breakdown, the reasons behind it, and its dollars by agency.

**REST API:**

| Endpoint | Returns |
|---|---|
| `GET /api/vendors` | All scored vendors, highest risk first |
| `GET /api/vendors/{uei}` | One vendor's score, reasons and dollars by agency (404 if unknown) |

## Design decisions

Why the system is built this way: [docs/decisions](docs/decisions/)

## Known issues / fixes needed

- **Growth signal is biased downward.** `Award Amount` is an award's lifetime value, so older awards look larger than new ones, and almost every vendor shows shrinking growth. Fix: use yearly obligations per fiscal year instead.
- **Decline isn't handled.** A large drop in new awards is reported as "normal". It should be its own case, and possibly a risk.
- **No vendor can reach HIGH.** With growth near 0, the maximum score is 60. Decide whether near-total single-agency dependence should be HIGH by itself.
- **Dedicated operators are flagged by hand.** Detect FFRDC / M&O operators automatically.
- **Large companies have many UEIs.** Divisions are scored separately; roll them up to a parent company.
- **Harvester caps at each vendor's 1,000 largest awards.** Smaller recent awards can be missed.
- **Both services share one database.** The harvester reads the watchlist directly; watchlist changes could be published through Kafka instead.
