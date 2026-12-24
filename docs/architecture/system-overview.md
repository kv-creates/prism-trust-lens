# PRISM QuickLens — on-device architecture

The Android application is the inference runtime. No server participates in the media scan path.

    User selects media / approves one screen frame
                        |
                        v
           Android media decoder (local)
              |                    |
              v                    v
          TFLite model         ML Kit bundled OCR
          (image/frame)              |
              |                     v
              |            English scam-signal model
              |                     |
              +----------+----------+
                         |
                         v
          Evidence report with explicit limits
                         |
                         v
              Local scan history only

## Runtime components

| Component | Runtime | Role |
|---|---|---|
| OfflineImageDetector | TensorFlow Lite Android runtime | Experimental single-image fake-like score |
| PrismMultimodalActivity | Android / MediaMetadataRetriever | Image decode and up to six video keyframes |
| ML Kit Text Recognition | Bundled on-device model | OCR on selected images and sampled frames |
| ScanEngine | Kotlin + scam_model.json asset | English scam-signal screening |
| Scan history | Room local database | Stores text preview and summary, not media attachment |

## Image model contract

The bundled upstream model accepts a 128×128 RGB float tensor normalized to [0, 1]. Its single output is documented as the real-class score. PRISM converts this to an experimental fake-like score as 1 minus realScore. The output is not calibrated and the upstream card warns of fake-class bias. There is no binary "genuine" verdict in this architecture.

## Video contract

Up to six evenly spaced keyframes are sampled from the first 90 seconds. The image classifier is applied to each keyframe. Average and range are surfaced as a frame screening summary only. It is not valid to call this a temporal video classifier or a face-swap detector.

## Network boundary

The Android manifest declares no Internet or network-state permission. No server URL, network client, API key or media upload is part of the Android runtime.

The services/api/ directory remains as a separate research prototype for backend experimentation; it is not referenced by the Android app. The site/ directory is a static GitHub Pages website and is not a model host.
