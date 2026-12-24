# "Link Google account" falls back to sign-in, and users are never merged

Linking keeps the anonymous Supabase user and its AI allowance. When the Google account already belongs to another user, the link is refused, so the app signs in to that user and leaves the anonymous one behind. Cards are not affected: they live only in `HelloDb`. Before this, a returning user had no way back into their account.

## Consequences

- The Settings row does nothing once an account is linked. A button that says "Link" must not sign anyone out, so switching accounts needs its own action.
- Two Supabase users are never merged as a side effect of sign-in. That is a data migration and needs its own spec.
