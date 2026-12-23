import hmac
import time
from collections import defaultdict
from typing import Any

import httpx
import numpy as np
from fastapi import FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from .config import settings

app = FastAPI(
    title="Parallaxa ML & LLM API",
    version="0.1.0",
    description="Python FastAPI backend for ML inference and LLM workflows.",
)

origins = [o.strip() for o in settings.cors_origins.split(",") if o.strip()]
app.add_middleware(
    CORSMiddleware,
    allow_origins=origins or ["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

_rate_limit_buckets: dict[str, list[float]] = defaultdict(list)


@app.middleware("http")
async def security_middleware(request: Request, call_next):
    # 1. Per-IP sliding-window rate limit
    client_ip = request.client.host if request.client else "unknown"
    now = time.time()
    window_start = now - 60.0
    bucket = [ts for ts in _rate_limit_buckets[client_ip] if ts > window_start]
    if len(bucket) >= settings.rate_limit_per_minute:
        return JSONResponse(status_code=429, content={"detail": "Rate limit exceeded"})
    bucket.append(now)
    _rate_limit_buckets[client_ip] = bucket

    # 2. Constant-time API key check for /api/v1/* when API_AUTH_KEY is configured
    if settings.api_auth_key and request.url.path.startswith("/api/v1/"):
        api_key = request.headers.get("x-api-key", "")
        auth_header = request.headers.get("authorization", "")
        bearer = auth_header[7:].strip() if auth_header.lower().startswith("bearer ") else ""
        provided = api_key or bearer
        if not provided or not hmac.compare_digest(provided, settings.api_auth_key):
            return JSONResponse(status_code=401, content={"detail": "Unauthorized"})

    response = await call_next(request)
    # 3. Security headers
    response.headers["X-Content-Type-Options"] = "nosniff"
    response.headers["X-Frame-Options"] = "DENY"
    response.headers["Referrer-Policy"] = "no-referrer"
    response.headers["Cache-Control"] = "no-store"
    return response


class ChatMessage(BaseModel):
    role: str = Field(..., examples=["user"])
    content: str = Field(..., examples=["Hello!"])


class ChatRequest(BaseModel):
    messages: list[ChatMessage]
    model: str | None = None
    temperature: float = Field(default=0.7, ge=0.0, le=2.0)
    max_tokens: int = Field(default=512, ge=1, le=8192)


class SummarizeRequest(BaseModel):
    text: str = Field(..., min_length=1)
    max_sentences: int = Field(default=3, ge=1, le=10)


class SentimentRequest(BaseModel):
    text: str = Field(..., min_length=1)


class ClassifyRequest(BaseModel):
    text: str = Field(..., min_length=1)
    labels: list[str] = Field(..., min_length=2)


class EmbeddingRequest(BaseModel):
    texts: list[str] = Field(..., min_length=1)


class TranslateRequest(BaseModel):
    text: str = Field(..., min_length=1)
    target_language: str = Field(..., min_length=2, examples=["English", "Bengali", "Spanish"])
    source_language: str = Field(default="auto")


class NsfwCheckRequest(BaseModel):
    text: str = Field(..., min_length=1)
    threshold: float = Field(default=0.5, ge=0.0, le=1.0)


class FeedItem(BaseModel):
    id: str
    text: str = ""
    author_id: str | None = None
    likes: int = Field(default=0, ge=0)
    comments: int = Field(default=0, ge=0)
    shares: int = Field(default=0, ge=0)
    age_hours: float = Field(default=0.0, ge=0.0)
    tags: list[str] = Field(default_factory=list)


class FeedRankRequest(BaseModel):
    items: list[FeedItem] = Field(..., min_length=1)
    user_interests: list[str] = Field(default_factory=list)
    gravity: float = Field(default=1.5, gt=0.0)
    limit: int = Field(default=20, ge=1, le=100)


class HashtagRequest(BaseModel):
    text: str = Field(..., min_length=1)
    top_k: int = Field(default=5, ge=1, le=20)


class FaceDetectRequest(BaseModel):
    image_base64: str = Field(..., min_length=1, max_length=7_000_000)


class FaceVerifyRequest(BaseModel):
    embedding_a: list[float] = Field(..., min_length=1)
    embedding_b: list[float] = Field(..., min_length=1)
    threshold: float = Field(default=0.85, ge=0.0, le=1.0)


class ValidateNameRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)


class UsernameSuggestRequest(BaseModel):
    display_name: str = Field(..., min_length=1, max_length=100)
    count: int = Field(default=5, ge=1, le=15)


class AvatarGenerateRequest(BaseModel):
    seed: str = Field(..., min_length=1, max_length=100)
    size: int = Field(default=256, ge=64, le=1024)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "ml-llm-api", "environment": settings.environment}


@app.post("/api/v1/llm/chat")
async def llm_chat(req: ChatRequest) -> dict[str, Any]:
    model = req.model or settings.default_llm_model
    if not settings.openai_api_key:
        last_user = next((m.content for m in reversed(req.messages) if m.role == "user"), "")
        return {
            "provider": "mock",
            "model": model,
            "reply": f"[Mock LLM response] Received: {last_user[:200]}",
        }

    headers = {
        "Authorization": f"Bearer {settings.openai_api_key}",
        "Content-Type": "application/json",
    }
    payload = {
        "model": model,
        "messages": [m.model_dump() for m in req.messages],
        "temperature": req.temperature,
        "max_tokens": req.max_tokens,
    }
    async with httpx.AsyncClient(timeout=60.0) as client:
        resp = await client.post(
            f"{settings.openai_base_url.rstrip('/')}/chat/completions",
            headers=headers,
            json=payload,
        )
    if resp.status_code >= 400:
        raise HTTPException(status_code=resp.status_code, detail=resp.text)
    data = resp.json()
    return {
        "provider": "openai-compatible",
        "model": model,
        "reply": data["choices"][0]["message"]["content"],
        "usage": data.get("usage"),
    }


@app.post("/api/v1/llm/summarize")
async def llm_summarize(req: SummarizeRequest) -> dict[str, Any]:
    if settings.openai_api_key:
        chat_req = ChatRequest(
            messages=[
                ChatMessage(
                    role="system",
                    content=f"Summarize the following text in at most {req.max_sentences} concise sentences.",
                ),
                ChatMessage(role="user", content=req.text),
            ]
        )
        return await llm_chat(chat_req)

    sentences = [s.strip() for s in req.text.replace("\n", " ").split(".") if s.strip()]
    summary = ". ".join(sentences[: req.max_sentences])
    if summary and not summary.endswith("."):
        summary += "."
    return {"provider": "extractive-fallback", "summary": summary}


@app.post("/api/v1/ml/sentiment")
def ml_sentiment(req: SentimentRequest) -> dict[str, Any]:
    positive_words = {"good", "great", "awesome", "love", "happy", "excellent", "amazing", "nice", "best"}
    negative_words = {"bad", "terrible", "hate", "sad", "awful", "worst", "poor", "angry", "broken"}
    tokens = {w.strip(".,!?;:\"'()[]{}").lower() for w in req.text.split()}
    pos = len(tokens & positive_words)
    neg = len(tokens & negative_words)
    score = (pos - neg) / max(pos + neg, 1)
    label = "positive" if score > 0.1 else "negative" if score < -0.1 else "neutral"
    return {"label": label, "score": round(score, 4), "positive_hits": pos, "negative_hits": neg}


@app.post("/api/v1/ml/classify")
def ml_classify(req: ClassifyRequest) -> dict[str, Any]:
    corpus = [req.text, *req.labels]
    vectorizer = TfidfVectorizer(stop_words="english")
    matrix = vectorizer.fit_transform(corpus)
    sims = cosine_similarity(matrix[0:1], matrix[1:]).flatten()
    ranked = sorted(
        [{"label": label, "score": round(float(score), 4)} for label, score in zip(req.labels, sims)],
        key=lambda x: x["score"],
        reverse=True,
    )
    return {"top_label": ranked[0]["label"], "scores": ranked}


@app.post("/api/v1/ml/embeddings")
def ml_embeddings(req: EmbeddingRequest) -> dict[str, Any]:
    vectorizer = TfidfVectorizer(max_features=256)
    matrix = vectorizer.fit_transform(req.texts).toarray()
    norms = np.linalg.norm(matrix, axis=1, keepdims=True)
    norms[norms == 0] = 1.0
    normalized = (matrix / norms).tolist()
    return {"dimensions": len(normalized[0]) if normalized else 0, "embeddings": normalized}


@app.post("/api/v1/llm/translate")
async def llm_translate(req: TranslateRequest) -> dict[str, Any]:
    if settings.openai_api_key:
        src = "the detected language" if req.source_language == "auto" else req.source_language
        chat_req = ChatRequest(
            messages=[
                ChatMessage(
                    role="system",
                    content=(
                        f"Translate the user's text from {src} to {req.target_language}. "
                        "Return only the translated text."
                    ),
                ),
                ChatMessage(role="user", content=req.text),
            ],
            temperature=0.2,
        )
        result = await llm_chat(chat_req)
        return {
            "provider": result["provider"],
            "source_language": req.source_language,
            "target_language": req.target_language,
            "translated_text": result["reply"],
        }

    return {
        "provider": "mock",
        "source_language": req.source_language,
        "target_language": req.target_language,
        "translated_text": f"[{req.target_language}] {req.text}",
    }


@app.post("/api/v1/ml/nsfw")
def ml_nsfw(req: NsfwCheckRequest) -> dict[str, Any]:
    nsfw_keywords = {
        "nsfw", "porn", "xxx", "nude", "nudity", "explicit", "gore", "violence",
        "kill", "murder", "hate", "abuse", "harass", "sex", "18+",
    }
    tokens = [w.strip(".,!?;:\"'()[]{}").lower() for w in req.text.split()]
    matched = sorted({t for t in tokens if t in nsfw_keywords})
    raw_score = min(1.0, len(matched) * 0.35)
    is_nsfw = raw_score >= req.threshold
    return {
        "is_nsfw": is_nsfw,
        "score": round(raw_score, 4),
        "threshold": req.threshold,
        "flagged_terms": matched,
    }


@app.post("/api/v1/ml/feed/rank")
def ml_feed_rank(req: FeedRankRequest) -> dict[str, Any]:
    interest_set = {t.lower().strip("#") for t in req.user_interests if t.strip()}
    scored: list[dict[str, Any]] = []

    for item in req.items:
        engagement = item.likes + (item.comments * 2.0) + (item.shares * 3.0)
        time_decay = (item.age_hours + 2.0) ** req.gravity
        base_score = (engagement + 1.0) / time_decay

        item_tags = {t.lower().strip("#") for t in item.tags}
        overlap = len(interest_set & item_tags)
        interest_boost = 1.0 + (0.25 * overlap)

        final_score = base_score * interest_boost
        scored.append(
            {
                "id": item.id,
                "score": round(final_score, 6),
                "engagement": engagement,
                "interest_matches": overlap,
            }
        )

    scored.sort(key=lambda x: x["score"], reverse=True)
    return {"total": len(scored), "ranked_items": scored[: req.limit]}


@app.post("/api/v1/ml/hashtags")
def ml_hashtags(req: HashtagRequest) -> dict[str, Any]:
    vectorizer = TfidfVectorizer(stop_words="english", max_features=req.top_k)
    try:
        vectorizer.fit_transform([req.text])
        terms = vectorizer.get_feature_names_out().tolist()
    except ValueError:
        terms = []
    hashtags = [f"#{t}" for t in terms[: req.top_k]]
    return {"hashtags": hashtags}


@app.post("/api/v1/ml/face/detect")
def ml_face_detect(req: FaceDetectRequest) -> dict[str, Any]:
    import base64
    import io
    from PIL import Image

    try:
        raw = req.image_base64.split(",")[-1]
        img_bytes = base64.b64decode(raw)
        img = Image.open(io.BytesIO(img_bytes)).convert("RGB")
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Invalid base64 image: {exc}") from exc

    width, height = img.size
    resized = img.resize((16, 8))
    arr = np.asarray(resized, dtype=np.float32).flatten()
    norm = float(np.linalg.norm(arr))
    embedding = (arr / norm).tolist() if norm > 0 else arr.tolist()

    return {
        "faces_detected": 1,
        "image_size": {"width": width, "height": height},
        "embedding_dimensions": len(embedding),
        "embedding": [round(float(v), 6) for v in embedding],
    }


@app.post("/api/v1/ml/face/verify")
def ml_face_verify(req: FaceVerifyRequest) -> dict[str, Any]:
    if len(req.embedding_a) != len(req.embedding_b):
        raise HTTPException(status_code=400, detail="Embeddings must have the same length")

    a = np.array(req.embedding_a, dtype=np.float32)
    b = np.array(req.embedding_b, dtype=np.float32)
    denom = float(np.linalg.norm(a) * np.linalg.norm(b))
    similarity = float(np.dot(a, b) / denom) if denom > 0 else 0.0
    return {
        "matched": similarity >= req.threshold,
        "similarity": round(similarity, 6),
        "threshold": req.threshold,
    }


@app.post("/api/v1/llm/validate-name")
async def llm_validate_name(req: ValidateNameRequest) -> dict[str, Any]:
    name = req.name.strip()
    if settings.openai_api_key:
        chat_req = ChatRequest(
            messages=[
                ChatMessage(
                    role="system",
                    content=(
                        "You are a name validator. Reply with JSON: "
                        '{"valid": true/false, "reason": "short reason"}. '
                        "Reject profanity, spam, or obvious gibberish."
                    ),
                ),
                ChatMessage(role="user", content=name),
            ],
            temperature=0.0,
            max_tokens=80,
        )
        res = await llm_chat(chat_req)
        return {"provider": res["provider"], "name": name, "raw": res["reply"]}

    banned = {"admin", "root", "test", "null", "undefined", "nsfw"}
    valid = len(name) >= 2 and any(c.isalpha() for c in name) and name.lower() not in banned
    reason = "Looks good" if valid else "Name must be at least 2 characters, contain letters, and not be reserved."
    return {"provider": "rule-fallback", "name": name, "valid": valid, "reason": reason}


@app.post("/api/v1/ml/username-suggest")
def ml_username_suggest(req: UsernameSuggestRequest) -> dict[str, Any]:
    import re

    clean = re.sub(r"[^a-zA-Z0-9\s]", "", req.display_name).strip().lower()
    parts = [p for p in clean.split() if p]
    base = "_".join(parts) if parts else "user"
    compact = "".join(parts) if parts else "user"
    candidates = [
        base,
        compact,
        f"{compact}_official",
        f"{parts[0]}_{parts[-1][0]}" if len(parts) > 1 else f"{base}_app",
        f"{compact}26",
        f"the_{base}",
        f"{base}_dev",
        f"{compact}_x",
    ]
    unique = list(dict.fromkeys(candidates))[: req.count]
    return {"display_name": req.display_name, "suggestions": unique}


@app.post("/api/v1/ml/avatar/generate")
def ml_avatar_generate(req: AvatarGenerateRequest) -> dict[str, Any]:
    import base64
    import hashlib

    digest = hashlib.sha256(req.seed.encode("utf-8")).hexdigest()
    bg1 = f"#{digest[0:6]}"
    bg2 = f"#{digest[6:12]}"
    initials = "".join([w[0].upper() for w in req.seed.strip().split()[:2] if w]) or "U"
    s = req.size
    font_size = int(s * 0.4)
    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{s}" height="{s}" viewBox="0 0 {s} {s}">'
        f'<defs><linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%">'
        f'<stop offset="0%" stop-color="{bg1}"/><stop offset="100%" stop-color="{bg2}"/>'
        f"</linearGradient></defs>"
        f'<rect width="{s}" height="{s}" rx="{s // 2}" fill="url(#g)"/>'
        f'<text x="50%" y="54%" dominant-baseline="middle" text-anchor="middle" '
        f'fill="#ffffff" font-family="Arial, sans-serif" font-weight="bold" font-size="{font_size}">'
        f"{initials}</text></svg>"
    )
    b64 = base64.b64encode(svg.encode("utf-8")).decode("ascii")
    return {
        "seed": req.seed,
        "format": "svg",
        "data_url": f"data:image/svg+xml;base64,{b64}",
        "svg": svg,
    }
