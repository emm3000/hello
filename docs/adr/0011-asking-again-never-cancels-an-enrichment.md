# Asking again never cancels an enrichment

Each card has one unit of background work that asks the AI for its note. The app asks for that work again at every launch, for each card still pending. When the work is already waiting or running, the new request is ignored (`ExistingWorkPolicy.KEEP`), because the server finishes and charges a request even when the app has stopped waiting for it.

## Considered options

- **Replace the old work with the new one (`REPLACE`).** Used and removed. It made a retry by hand start at once, instead of being lost behind work that was waiting for its next attempt. But every launch cancelled the work that was running, and its credit was spent for nothing.

## Consequences

Asking again does not shorten the wait of a pending card. A retry by hand is offered only on a failed card, after its work has given up.
