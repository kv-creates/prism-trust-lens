# PRISM QuickLens — research and standards references

This bibliography records research and standards relevant to the model families, media-forensics evaluation, provenance, and responsible-AI documentation used by PRISM.

The papers below are **background and evaluation references**. Their reported results are not PRISM results, and inclusion here does not imply that a particular paper's model or dataset is bundled in the Android app.

## Vision models and image-generation detection

1. **Dosovitskiy, A. et al. (2021).** “An Image is Worth 16×16 Words: Transformers for Image Recognition at Scale.” *International Conference on Learning Representations (ICLR).*  
   [OpenReview paper](https://openreview.net/forum?id=YicbFdNTTy) · [arXiv:2010.11929](https://arxiv.org/abs/2010.11929)  
   Background for the Vision Transformer architecture family used by the two image classifiers.

2. **Park, J. & Owens, A. (2025).** “Community Forensics: Using Thousands of Generators to Train Fake Image Detectors.” *IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR).*  
   [CVF Open Access paper](https://openaccess.thecvf.com/content/CVPR2025/html/Park_Community_Forensics_Using_Thousands_of_Generators_to_Train_Fake_Image_Detectors_CVPR_2025_paper.html) · [arXiv:2411.04125](https://arxiv.org/abs/2411.04125)  
   Studies detector generalization across a diverse set of image generators. The Detectra v3 upstream card describes fine-tuning from Community Forensics ViT-S; PRISM has not independently audited the upstream training data.

## Face manipulation and deepfake evaluation

3. **Rössler, A. et al. (2019).** “FaceForensics++: Learning to Detect Manipulated Facial Images.” *IEEE/CVF International Conference on Computer Vision (ICCV).*  
   [arXiv:1901.08971](https://arxiv.org/abs/1901.08971) · [DOI:10.1109/ICCV.2019.00009](https://doi.org/10.1109/ICCV.2019.00009)  
   A widely used face-manipulation benchmark and evaluation reference. It is cited here as research context, not as a claim that PRISM's face model was trained on FaceForensics++.

4. **Yan, Z. et al. (2023).** “DeepfakeBench: A Comprehensive Benchmark of Deepfake Detection.” *Advances in Neural Information Processing Systems (NeurIPS), Datasets and Benchmarks Track.*  
   [NeurIPS paper](https://proceedings.neurips.cc/paper_files/paper/2023/hash/0e735e4b4f07de483cbe250130992726-Abstract-Datasets_and_Benchmarks.html) · [arXiv:2307.01426](https://arxiv.org/abs/2307.01426)  
   Motivates consistent preprocessing, datasets, metrics, and reproducible protocols. PRISM does not currently publish a DeepfakeBench evaluation.

## Responsible AI and provenance

5. **Tabassi, E. (2023).** *Artificial Intelligence Risk Management Framework (AI RMF 1.0).* National Institute of Standards and Technology, NIST AI 100-1.  
   [NIST publication](https://doi.org/10.6028/NIST.AI.100-1) · [Official PDF](https://nvlpubs.nist.gov/nistpubs/ai/NIST.AI.100-1.pdf)  
   A voluntary risk-management framework. PRISM's documentation practices—explicit scope, known limitations, data handling, and evaluation gaps—are organized with this framework as context; this is not a certification.

6. **Coalition for Content Provenance and Authenticity (C2PA).** *C2PA Technical Specifications.*  
   [Official specification site](https://spec.c2pa.org/)  
   Describes content provenance and authenticity credentials. C2PA is not an AI-image detector, and C2PA credential verification is not implemented in the offline Android scan.

## Active upstream model references

7. **TensorFold.** *Detectra v3 model card.*  
   [Hugging Face model card](https://huggingface.co/TensorFold/detectra-v1)  
   Upstream architecture, preprocessing, model revision, license declaration, and publisher-reported evaluation.

8. **onnx-community.** *Deep-Fake-Detector-v2-Model-ONNX model card.*  
   [Hugging Face model card](https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX)  
   Upstream architecture, labels, license declaration, and publisher-reported evaluation.

## Official runtime documentation

9. **Microsoft ONNX Runtime.** *ONNX Runtime documentation.*  
   [Official documentation](https://onnxruntime.ai/docs/)  
   Runtime reference for opening and executing the bundled ONNX models.

10. **Google ML Kit.** *Face detection for Android.*  
    [Official Android guide](https://developers.google.com/ml-kit/vision/face-detection/android)  
    Describes face-detection options and Android integration. Face detection locates faces; it does not classify a face as manipulated.

11. **Google ML Kit.** *Text recognition for Android.*  
    [Official Android guide](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)  
    Documentation for on-device OCR integration.

## Interpretation rule

Upstream benchmarks are not interchangeable with PRISM's own performance. Before making an accuracy, fairness, or robustness claim about PRISM, publish the evaluated model revision, dataset source and license, held-out split, preprocessing, threshold selection, confusion matrix, precision, recall, F1, false-positive rate, false-negative rate, and subgroup results.
