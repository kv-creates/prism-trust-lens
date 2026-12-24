# PRISM red-team plan (formal results not yet measured)

Use only generated or openly licensed non-personal test artifacts and synthetic claims.

Test categories:
- benign compression, resizing, screen capture, crops and re-encoding;
- synthetic local edits, frame duplication, temporal jitter and compositing;
- generated TTS pitch/spectral/splice/codec transforms and benign voice filters;
- prompt injection embedded in images, subtitles, QR codes and captions;
- malicious/forged URLs and payment urgency in OCR text;
- malformed, oversized, truncated and unsupported media files;
- subgroup shifts across synthetic render palettes, animation styles and generated TTS language groups;
- privacy attempts to trigger server upload without the corresponding consent checkbox.

Record modality, test ID, expected safe behavior, observed status, false positives/negatives, latency, failure mode and remediation. Do not claim external review or a successful red-team pass until an independent team completes it.
