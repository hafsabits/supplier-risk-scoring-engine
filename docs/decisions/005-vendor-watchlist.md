# 005: Score vendors from a watchlist

**Status:** Accepted

## Context
The harvester originally fetched the 2,000 largest contracts changed in the
last 30 days. That was only a snapshot of each vendor's work. In the corrected
concentration query, all of the top 15 vendors showed 1 agency and 100%
concentration, but a 30-day sample could not tell us whether that was true over
time. It also could not support a year-over-year growth signal.

## Decision
Keep a watchlist of vendors we are evaluating and fetch up to 5 years of contract
awards for each one.

## Alternatives
- **Keep fetching recent awards:** simple, but doesn't provide vendor history.
- **Fetch every federal contractor:** broad coverage, but adds a lot of overhead
  for vendors we may never need.

## Tradeoffs
- We only score vendors on the list, so we can miss vendors we didn't know we
  would need.
- Each harvest makes more API calls per vendor.
- The demo list contains 25 large vendors chosen to show different risk patterns.
  It is not a real company's supplier list.

## Revisit when
Needs change and we have to discover new vendors. A future capability search
could help add and remove vendors from the watchlist.

## Evidence
- Awards grew from 2,000 to 12,005 after the change.
- With 5 years of history, watchlist vendors ranged from about 20% to 100%
  concentration. Large contractors worked with as many as 31 agencies, while
  national labs stayed near 100% because they serve one agency by design.
- Code: `WatchlistRepository`, `AwardHarvesterService`, `schema.sql`
