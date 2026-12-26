# 0004. Internet only for links the user sends

**Status:** Accepted · **Date:** 2026-12-26

## Context

Browsers usually share only the address of a page. Without internet access, the app cannot turn it into text. Luan chose this option on 2026-12-25.

## Decision

- Request internet permission and use it only to open a link the user pastes or shares.
- Accept only encrypted connections and public addresses. Send no cookies, account, or identifier.
- Extract the article on the phone, in the `regras` module, without a third-party service.

## Consequences

The visited site sees the phone's address, as in any browser. Pages that require a login, a subscription, or a script to show their text do not open; the app says so and suggests selecting the text.
