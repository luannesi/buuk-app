# 0003. PDF text extracted on the device

**Status:** Accepted, not yet implemented · **Date:** 2026-12-25

## Context

Sending files to a server would break the family's privacy rule, and reading PDF text through Android itself depends on a recent version.

## Decision

Extract the text on the phone with PdfBox-Android, clean it in the `regras` module, and store only the resulting text.

## Consequences

The package grows. Multi-column pages may come out in the wrong order. Scanned files have no text.
