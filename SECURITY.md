# Security policy

## Scope

This repository contains an Android proof of concept and a separate retained API research prototype. The Android 2.0.0 media scan is designed to run locally. Security reports should identify the affected module, app version/commit, Android version, and reproducible impact where possible.

## Reporting a vulnerability

Please do not publish exploitable details, personal data, private media, authentication tokens, or proof-of-concept payloads in a public issue.

Use GitHub's private vulnerability reporting for this repository when it is available. If private reporting is unavailable, contact the repository owner through a private channel before public disclosure. Do not assume that public issue reports are confidential.

## Supported release status

PRISM QuickLens is a hackathon proof of concept, not a security-audited consumer product. No service-level agreement, bug-bounty program, guaranteed response time, or production support commitment is offered.

## Security-sensitive areas

- Android overlay and screen-capture permission flows.
- Temporary app-private media cache and local scan history.
- Model-file integrity and pinned upstream model revisions.
- Android manifest permissions and transitive SDK permissions.
- The separate services/api research prototype, if deployed independently.

## Safe testing

Only use test media and accounts that you own or are authorized to assess. Do not upload private or sensitive content to reproduce a model issue. Avoid destructive tests against third-party systems.
