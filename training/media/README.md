# Original media model experiments
Install torch, numpy and Pillow. Prepare a licensed, captioned JSONL dataset. Image paths are PNG/JPEG; cloud paths are float32 .npy Nx3 arrays. Paths are relative to the manifest.
- python training/media/train_media.py image train --data images.jsonl --weights image.pt
- python training/media/train_media.py image generate --weights image.pt --prompt "forest" --output forest.png
- python training/media/train_media.py cloud train --data clouds.jsonl --weights cloud.pt
- python training/media/train_media.py cloud generate --weights cloud.pt --prompt "chair" --output chair.obj
Random initialization; checkpoint/resume. 64x64 diffusion prototype, and conditional point cloud VAE (vertices only, no faces/UV/materials). Neither is trained or bundled with the APK. Not photorealistic or full mesh generation. No internet scraping or third-party weights.
