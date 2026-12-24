# PRISM active media model card

## Model
- Name: Imager-1-Pro
- Repository: `Imagers/imager-1-pro`
- Architecture: ConvNeXt-Base image classifier, 89M parameters
- License: Apache-2.0
- Training data reported by publisher: Defactify, with authentic and AI-generated image samples (DALL·E 3, Midjourney v6, SDXL and Stable Diffusion 3)
- Deployment: local inference inside the PRISM API container; weights are bundled into the Cloud Run image

## Intended use
Estimate whether a selected image contains signals associated with AI-generated imagery. For video, PRISM samples up to six frames from the first 30 seconds and runs the same image model on each frame. The per-frame output is aggregated for an indicative AI-generation signal.

## Not intended for
- Proving that a photograph or video is authentic.
- Detecting all face swaps, face reenactment, lip-sync manipulation, voice cloning, or synthetic audio.
- Identifying individuals or inferring sensitive personal attributes.
- Making financial, legal, employment, or safety-critical decisions without independent verification.

## Performance and limitations
The upstream model card reports its own validation results: 99.33% accuracy, 99.60% F1 for the AI-generated class, 99.78% AUC and 99.00% TPR at 1% FPR. These are the publisher's reported results on its validation split, not independent PRISM measurements and not a guarantee on screenshots, compressed social-media media, unseen generators, crops, recaptured screens or edited content.

PRISM does not relabel this score as a probability that the entire claim is true or the content is fraudulent. A low score means only that this model did not find a strong AI-image signal. If the model cannot load or returns no score, the API reports `INCONCLUSIVE`.

## Video coverage
The current local video pipeline analyzes sampled visual frames only. It does not process the audio track, identify voice clones, or assess lip synchronization. Dedicated face-deepfake/video coverage is an optional Sightengine provider path and requires provider credentials; its video models are not in the free tier.

## Data and privacy
PRISM uses the publisher's pre-trained open-weight model. PRISM does not fine-tune on user submissions, does not retain raw uploads, and does not use user submissions for training. The pre-trained model's data lineage is described by its publisher; PRISM has not independently audited the underlying Defactify data.

## References
- Model card: https://huggingface.co/Imagers/imager-1-pro
- Weights license: Apache-2.0 as stated by the model repository
