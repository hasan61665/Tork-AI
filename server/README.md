# Tork AI optional private model server

Runs on your own computer or GPU host, not a hosted service provided by this repository. No paid AI API is required; hardware, internet for the initial weights and hosting may cost money. The APK sends prompts only when the server is enabled in its menu. No prompts are automatically sent to the server for background training.

## Setup
Python 3.11; install the CUDA-compatible PyTorch distribution for your GPU first if needed. Create a virtual environment and install requirements.txt. Review each model license before downloading. Set TORK_ENGINE_TOKEN to a random secret of at least 24 characters. Start in the server directory:

    python -m uvicorn app:app --host 127.0.0.1 --port 8000

Use a trusted HTTPS reverse proxy with authentication, firewall and rate limits; do not expose an unauthenticated port. Allow long inference timeouts. Enter the HTTPS base address and token in Tork AI > Kendi üretim sunucum. No default public endpoint. Models download on first request; reserve substantial disk space and GPU memory. Text works on CPU but may be slow. Image and mesh routes require CUDA. One request at a time to avoid GPU contention.

- Qwen2.5-1.5B-Instruct and Qwen2.5-Coder-1.5B-Instruct: Apache-2.0.
- SDXL base 1.0: CreativeML Open RAIL++-M, usage restrictions.
- Shap-E: review the model card and repository license. Outputs experimental mesh with vertex appearance, not guaranteed UV-mapped production models.
- Gemma 3 1B IT: separate Gemma license; imported locally via MediaPipe in Android.

This server has not been run with actual model weights in CI. Python syntax smoke test only. Model outputs may be incorrect, unsafe, or unusable; review before running generated code. No automatic execution, no uploads of private conversations for model training. 
