# A credit is taken first and never refunded

Every request that reaches the providers costs one credit, taken before the call, even if the word is refused or every provider fails. All three outcomes spend the same scarce thing, and one rule leaves no way to reach a provider for free. If the credit cannot be checked, the function refuses the request: a short outage costs less than unlimited free calls.

## Considered options

- **Refund failures, or count refusals separately.** Built and removed: a refund that failed or a pending row that expired gave away free calls.
- **A lifetime allowance.** Rejected: spaced repetition needs days of use to show its value, so the allowance renews daily.
