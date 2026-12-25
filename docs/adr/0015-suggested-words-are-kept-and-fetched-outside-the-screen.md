# Suggested words are kept, and fetched outside the screen

Asking the AI for words costs a credit. So the last group of words is stored in `HelloDb`, and Suggest shows it again while a word in it can still be added. The request does not belong to the screen: it goes on when the user leaves, and its words are stored when they arrive.

## Considered options

- **Ask each time the screen opens, as part of the screen.** Used first and removed. Every visit was a new request, and leaving before the answer lost the words after the credit was spent.

## Consequences

The user can open Suggest many times and see the same words. The daily words notification uses the same stored group, and replaces it once the user has seen it.
