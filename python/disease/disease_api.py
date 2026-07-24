r"""
Plant disease inference API for the integrated pest monitor project.

This service does not modify project A. It loads project A model/config/metadata
in read-only mode and exposes HTTP endpoints for project B.
"""

import argparse
import base64
import io
import sys
import uuid
from pathlib import Path

import numpy as np
import torch
import uvicorn
import yaml
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from PIL import Image


PROJECT_B_ROOT = Path(__file__).resolve().parents[2]
PROJECT_ROOT = PROJECT_B_ROOT.parents[1]
CODE_ROOT = PROJECT_ROOT / "code"
if str(CODE_ROOT) not in sys.path:
    sys.path.insert(0, str(CODE_ROOT))

from src.distill_model import build_distill_model  # noqa: E402
from src.gradcam import find_target_layers, generate_heatmap, register_hooks, remove_hooks  # noqa: E402
from src.metadata_utils import load_project_metadata  # noqa: E402
from src.transforms import get_inference_transforms  # noqa: E402


DEFAULT_CONFIG = CODE_ROOT / "config" / "config_common_mixed_pretrained_aug.yaml"
DEFAULT_WEIGHTS = CODE_ROOT / "outputs" / "common_mixed_pretrained_aug" / "weights" / "distill" / "best.pt"


class RecognizeRequest(BaseModel):
    image: str = Field(..., description="Base64 image or data URL")
    top_k: int = Field(3, ge=1, le=5)
    enable_gradcam: bool = False


class RuntimeState:
    config_path: Path = DEFAULT_CONFIG
    weights_path: Path = DEFAULT_WEIGHTS
    config = None
    device = None
    model = None
    transforms = None
    class_mapping = None
    treatment_guide = None
    target_layer_name = None


state = RuntimeState()
app = FastAPI(title="Plant Disease Recognition API", version="0.1.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


def load_config(path):
    with open(path, "r", encoding="utf-8") as file:
        return yaml.safe_load(file)


def load_runtime(config_path, weights_path):
    state.config_path = Path(config_path).resolve()
    state.weights_path = Path(weights_path).resolve()
    state.config = load_config(state.config_path)
    state.device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    state.model = build_distill_model(
        model_name=state.config["baseline"]["model"],
        pretrained=False,
        num_classes=state.config["data"]["num_classes"],
        distill_dim=state.config["distill"].get("distill_dim", 1000),
        device=state.device,
    )
    checkpoint = torch.load(state.weights_path, map_location=state.device, weights_only=False)
    state.model.load_state_dict(checkpoint["model_state_dict"], strict=True)
    state.model.eval()
    state.transforms = get_inference_transforms(state.config)
    state.class_mapping, state.treatment_guide = load_project_metadata(CODE_ROOT, state.config)
    state.target_layer_name = find_target_layers(state.model)[-1]


@app.get("/health")
def health():
    return {
        "status": "ok" if state.model is not None else "not_loaded",
        "model": "mobilevit_s_common_mixed_distill",
        "class_set": "common_mixed_27",
        "classes": state.config["data"]["num_classes"] if state.config else None,
        "device": str(state.device) if state.device else None,
        "config": str(state.config_path),
        "weights": str(state.weights_path),
    }


@app.get("/classes")
def classes():
    ensure_loaded()
    return [
        {
            "classId": int(class_id),
            "nameZh": info["zh"],
            "nameEn": info.get("en", ""),
            "folderName": info.get("folder_name", ""),
            "plantdocFolder": info.get("plantdoc_folder", ""),
            "experimentStatus": info.get("experiment_status", ""),
        }
        for class_id, info in sorted(state.class_mapping.items(), key=lambda item: int(item[0]))
    ]


@app.get("/classes/{class_id}")
def class_detail(class_id: int):
    ensure_loaded()
    key = str(class_id)
    if key not in state.class_mapping:
        raise HTTPException(status_code=404, detail="类别不存在")
    info = state.class_mapping[key]
    guide = state.treatment_guide.get(key, {})
    return {
        "classId": class_id,
        "nameZh": info["zh"],
        "nameEn": info.get("en", ""),
        "symptoms": guide.get("symptoms", ""),
        "treatment": guide.get("treatment", ""),
        "isHealthy": "健康" in info["zh"],
    }


@app.post("/recognize")
def recognize(request: RecognizeRequest):
    ensure_loaded()
    image = decode_image(request.image)
    transformed = state.transforms(image=np.array(image))["image"].unsqueeze(0).to(state.device)

    with torch.no_grad():
        class_logits, _ = state.model(transformed)
        probs = torch.softmax(class_logits, dim=1)[0]
        top_probs, top_indices = torch.topk(probs, k=request.top_k)

    topk = []
    for prob, index in zip(top_probs, top_indices):
        class_id = int(index.item())
        info = state.class_mapping[str(class_id)]
        topk.append(
            {
                "classId": class_id,
                "nameZh": info["zh"],
                "nameEn": info.get("en", ""),
                "confidence": float(prob.item()),
            }
        )

    top1 = topk[0]
    guide = state.treatment_guide.get(str(top1["classId"]), {})
    gradcam_image = ""
    gradcam_message = "未请求 Grad-CAM"
    if request.enable_gradcam:
        gradcam_image, gradcam_message = run_gradcam(image, transformed)

    return {
        "requestId": str(uuid.uuid4()),
        "modelKey": "mobilevit_s_common_mixed_distill",
        "classSet": "common_mixed_27",
        "top1": top1,
        "top3": topk[:3],
        "symptoms": guide.get("symptoms", ""),
        "treatment": guide.get("treatment", ""),
        "isHealthy": "健康" in top1["nameZh"],
        "gradcamImage": gradcam_image,
        "gradcamMessage": gradcam_message,
    }


@app.post("/gradcam")
def gradcam(request: RecognizeRequest):
    ensure_loaded()
    image = decode_image(request.image)
    transformed = state.transforms(image=np.array(image))["image"].unsqueeze(0).to(state.device)
    image_base64, message = run_gradcam(image, transformed)
    return {"gradcamImage": image_base64, "message": message}


def ensure_loaded():
    if state.model is None:
        raise HTTPException(status_code=503, detail="模型未加载")


def decode_image(image_data):
    try:
        if "," in image_data and image_data.strip().startswith("data:"):
            image_data = image_data.split(",", 1)[1]
        image_bytes = base64.b64decode(image_data)
        return Image.open(io.BytesIO(image_bytes)).convert("RGB")
    except Exception as error:
        raise HTTPException(status_code=400, detail=f"图片 base64 解析失败: {error}") from error


def run_gradcam(image, transformed):
    hook_data = register_hooks(state.model, state.target_layer_name)
    try:
        class_logits, _ = state.model(transformed)
        top1_index = int(torch.argmax(class_logits, dim=1).item())
        state.model.zero_grad()
        class_logits[0, top1_index].backward()
        heatmap = generate_heatmap(hook_data, image)
        return image_to_data_url(heatmap), f"Grad-CAM 已生成，目标层: {state.target_layer_name}"
    except Exception as error:
        return "", f"Grad-CAM 生成失败，但分类结果仍可参考: {error}"
    finally:
        remove_hooks(hook_data)


def image_to_data_url(image):
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    encoded = base64.b64encode(buffer.getvalue()).decode("ascii")
    return f"data:image/png;base64,{encoded}"


def main():
    parser = argparse.ArgumentParser(description="Plant disease recognition API")
    parser.add_argument("--config", default=str(DEFAULT_CONFIG))
    parser.add_argument("--weights", default=str(DEFAULT_WEIGHTS))
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8001)
    args = parser.parse_args()
    load_runtime(args.config, args.weights)
    uvicorn.run(app, host=args.host, port=args.port)


if __name__ == "__main__":
    main()
