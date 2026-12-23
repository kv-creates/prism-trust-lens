# PRISM architecture notes

Start with a modular monolith: API transport and trust evaluation are separate packages in one service deployment. This keeps the hackathon build straightforward while preserving a boundary for later service separation.

```text
Android / iOS
    -> versioned API
        -> input validation and normalization
        -> trust engine
            -> deterministic checks
            -> optional local model adapter
            -> score calibration and explanation assembly
        -> structured assessment response
```

The trust engine should accept normalized content and return typed signals. It should not own HTTP concerns, user interface copy, or data collection policy. API handlers should not implement scoring logic. A model adapter should expose a stable inference interface and report its version and availability.

The initial system should avoid fetching arbitrary URLs. If URL reputation or source verification becomes a required playbook feature, design a constrained provider interface with allowlists, timeouts, response-size limits, and explicit offline behavior.

See [the delivery roadmap](../roadmap/backend-and-ml-roadmap.md) for phases and acceptance criteria. Confirm this design against the hackathon playbook before locking the scope.
