# PRISM data policy and privacy safeguards

## Training-data policy

PRISM does not train or fine-tune on user uploads, private social-media media, or identifiable user data. It uses published pretrained model weights. The two active model publishers describe training data that contains **both real media and AI-generated/synthetic media**; both classes are necessary to learn a real-vs-generated decision. PRISM does not claim to have trained these upstream models itself.

- **Imager-1-Pro:** its upstream model card reports training on Defactify, with real photographs and AI-generated examples from DALL·E 3, Midjourney v6, SDXL and Stable Diffusion 3. The card lists Apache-2.0 for the weights but does not provide a complete per-image dataset-rights audit. PRISM has not independently audited the underlying images or verified every upstream licence.
- **GPTTrace v8:** its upstream model card reports real and generated videos from datasets it says permit commercial use, and releases weights under CC BY-SA 4.0. The card also states that three training groups were withdrawn after training when the publisher identified children and public figures in source footage; the released weights were not retrained. PRISM documents this caveat and does not claim an independent audit of every frame.
- **Sightengine:** optional third-party classifier; its internal training data is not controlled or audited by PRISM.

Training-data license and model-weight license are distinct. A model's open weight license does not itself prove every underlying training item was openly licensed. The current upstream dataset-rights audit is incomplete for Imager-1-Pro; do not market PRISM as having independently verified that audit.

## Runtime privacy

- Android captures only one screen frame after the system MediaProjection approval. It does not continuously record or silently read other apps.
- A separate explicit PRISM checkbox authorizes the selected media to be sent once to the PRISM API and the evidence providers enabled on that server.
- The Android client runs OCR locally. Extracted text can be included as context for news/fact-check lookups.
- API uploads are memory-processed and capped at 25 MiB. Video decoder temporary files are removed in a `finally` cleanup path. PRISM does not persist raw uploaded media or use it for training.
- isGenAI is requested with private/no-public-receipt settings. GDELT receives extracted claim text, not the raw media. Optional Sightengine and Google Cloud Vision receive media when their adapters are enabled.
- Provider keys are server-only secrets and must never be packaged in the APK or committed to GitHub.

Privacy limits: third-party providers process data under their own terms and retention rules; PRISM cannot make their retention promises. Cloud operators process media in memory and over network transit. Use HTTPS, access controls, request quotas and documented operational logging. The demo Cloud Run deployment is public and uses a best-effort per-instance IP rate limit, not user authentication or a globally coordinated abuse-prevention system.