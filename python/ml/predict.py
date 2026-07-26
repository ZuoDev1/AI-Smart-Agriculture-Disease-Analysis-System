"""文本分析推理服务"""
import json
from pathlib import Path
import numpy as np
import torch
import joblib

from preprocess.text_processor import (
    TextVectorizer, extract_keywords, CATEGORIES, SENTIMENTS, SENTIMENT_LABELS
)
from models.network import TextClassifier, predict

CATEGORY_CONFIDENCE_SHARPNESS = 3.5
AGRI_CATEGORY_KEYWORDS = {
    '病害资讯': ['病害', '病斑', '黄化', '卷曲', '晚疫病', '早疫病', '黑腐病', '白粉病', '锈病', '灰斑病', '病毒病', '疑似', '扩散', '传播'],
    '防治建议': ['防治', '建议', '喷施', '药剂', '清除', '病残体', '轮换', '杀菌剂', '铜制剂', '用药', '降低', '处理'],
    '田间巡检': ['巡检', '复核', '坐标', '采集', '样本', '田间', '地块', '大棚', '果园', '观察', '记录'],
    '农业政策': ['政策', '部门', '通知', '补贴', '监管', '规范', '台账', '示范', '推广'],
    '市场动态': ['价格', '市场', '供应', '采购', '销售', '订单', '农资', '批发', '需求'],
    '技术资料': ['模型', 'Grad-CAM', '热力图', '数据集', '增强', '蒸馏', '训练', '部署', '置信度', '映射'],
    '其他': ['系统', '维护', '公告', '演示', '培训', '运行', '文档'],
}


def sharpen_probs(probs: np.ndarray, power: float = CATEGORY_CONFIDENCE_SHARPNESS) -> np.ndarray:
    """Post-hoc confidence calibration for the small agriculture text classifier."""
    adjusted = np.power(np.clip(probs, 1e-8, 1.0), power)
    return adjusted / adjusted.sum(axis=-1, keepdims=True)


def apply_agri_keyword_prior(text: str, probs: np.ndarray, category_names: list) -> np.ndarray:
    """Blend the small ML model with deterministic agriculture-domain keyword priors."""
    adjusted = probs.copy()
    for index, name in enumerate(category_names):
        matches = sum(1 for keyword in AGRI_CATEGORY_KEYWORDS.get(name, []) if keyword in text)
        if matches:
            adjusted[:, index] += min(0.12 * matches, 0.48)
    return adjusted / adjusted.sum(axis=-1, keepdims=True)


class TextAnalyzer:
    """加载模型并提供分类+情感分析"""

    def __init__(self, model_dir: str = './saved_models'):
        self.model_dir = Path(model_dir)
        self.device = torch.device('cuda' if torch.cuda.is_available() else 'cpu')
        self._load_models()

    def _load_models(self):
        with open(self.model_dir / 'meta.json', 'r', encoding='utf-8') as f:
            self.meta = json.load(f)

        self.vectorizer = TextVectorizer.load(str(self.model_dir / 'vectorizer.pkl'))
        self.cat_encoder = joblib.load(str(self.model_dir / 'category_encoder.pkl'))
        self.sent_encoder = joblib.load(str(self.model_dir / 'sentiment_encoder.pkl'))

        input_dim = self.meta['input_dim']
        self.classifier = TextClassifier(input_dim, len(CATEGORIES)).to(self.device)
        self.classifier.load_state_dict(
            self._load_checkpoint(self.model_dir / 'classifier.pt')
        )

        self.sentiment_model = TextClassifier(input_dim, len(SENTIMENTS)).to(self.device)
        self.sentiment_model.load_state_dict(
            self._load_checkpoint(self.model_dir / 'sentiment.pt')
        )

    def _load_checkpoint(self, path: Path):
        """兼容 PyTorch 2.0+ 的 weights_only 参数"""
        try:
            return torch.load(path, map_location=self.device, weights_only=True)
        except TypeError:
            return torch.load(path, map_location=self.device)

    def analyze(self, text: str) -> dict:
        features = self.vectorizer.transform([text]).toarray()

        cat_pred, cat_conf, cat_probs = predict(self.classifier, features, self.device)
        sent_pred, sent_conf, sent_probs = predict(self.sentiment_model, features, self.device)
        cat_probs = apply_agri_keyword_prior(text, cat_probs, list(self.cat_encoder.classes_))
        cat_probs = sharpen_probs(cat_probs)
        cat_conf = cat_probs.max(axis=-1)
        cat_pred = cat_probs.argmax(axis=-1)

        category = self.cat_encoder.inverse_transform(cat_pred)[0]
        sentiment = self.sent_encoder.inverse_transform(sent_pred)[0]
        keywords = extract_keywords(text, top_k=5)

        return {
            'text': text,
            'category': category,
            'category_confidence': float(cat_conf[0]),
            'category_probs': {
                CATEGORIES[i]: float(cat_probs[0][i]) for i in range(len(CATEGORIES))
            },
            'sentiment': sentiment,
            'sentiment_label': SENTIMENT_LABELS.get(sentiment, sentiment),
            'sentiment_confidence': float(sent_conf[0]),
            'sentiment_probs': {
                SENTIMENTS[i]: float(sent_probs[0][i]) for i in range(len(SENTIMENTS))
            },
            'keywords': keywords
        }

    def analyze_batch(self, texts: list) -> list:
        return [self.analyze(t) for t in texts]
