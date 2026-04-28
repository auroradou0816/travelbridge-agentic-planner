#!/usr/bin/env bash
set -euo pipefail

MODEL_DIR="src/main/resources/onnx/all-MiniLM-L6-v2"
MODEL_FILE="$MODEL_DIR/model.onnx"
MODEL_URL="https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/main/onnx/model.onnx"

mkdir -p "$MODEL_DIR"

if [ -f "$MODEL_FILE" ]; then
  echo "ONNX model already exists: $MODEL_FILE"
  exit 0
fi

echo "Downloading all-MiniLM-L6-v2 ONNX model..."
curl -L "$MODEL_URL" -o "$MODEL_FILE"
echo "Saved to $MODEL_FILE"
