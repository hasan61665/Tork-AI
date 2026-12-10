# Tork Developer AI
Android, Turkish-first local coding chat. Separate application from Tork AI.
## Usage
Install the ARM64 debug APK, open the menu, download Qwen2.5-Coder-1.5B-Instruct Q4_K_M (about 1.07 GB) or import a compatible GGUF model. Once downloaded, inference uses the bundled llama.cpp server on loopback, without a cloud API. Allow additional space for model import/download and runtime memory. Attach UTF-8 source files, ask questions, copy code, export or preview fenced HTML. Conversation history is local. HTML preview blocks network and file access.
## Build
The dedicated GitHub Actions workflow cross-compiles llama.cpp with Android NDK and packages its executable in the APK. It records the upstream revision. An Android ARM64 device is required for runtime testing. The model is not included in the APK. The application is an initial coding assistant, not a full autonomous OpenCode agent or Android compiler.
## Upstream
llama.cpp (MIT): https://github.com/ggml-org/llama.cpp
Qwen model: https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF (consult model license).
