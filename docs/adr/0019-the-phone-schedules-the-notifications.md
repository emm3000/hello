# The phone schedules the notifications

A daily notification should bring new words to the user at a time they choose. WorkManager schedules it on the phone, like the study reminder. The user's words stay in `HelloDb`. A request for new words sends only short lists: the most recent words, and what was already suggested.

## Considered options

- **Push from the server.** Rejected: the backend does not have the user's words. It would also need a push token and the time zone of each user, and a change in the Data safety form.
