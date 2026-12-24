# Graduation to production is one-way

A young card asks English to Spanish, and a mature one asks Spanish to English. Once a card reaches production it stays there, even after a failure, which is why `FsrsCard.productionSince` is stored and never cleared.

## Considered options

- **Recompute the direction on every review.** Rejected: production is harder, so the card fails, loses stability, returns to recognition, matures and fails again. It never graduates.
- **Let the user choose the direction.** Rejected: production from day one raises the failure rate and drives people away.
