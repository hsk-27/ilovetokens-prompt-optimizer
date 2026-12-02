# ============================================================================
# ILOVETOKENS GENERATIVE LLM CLIENT
# Zero-dependency REST client for Gemini API with local heuristic fallback.
# ============================================================================

import json
import os
import re
import time
import urllib.error
import urllib.request
from typing import Dict, Any, Optional


DEFAULT_GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-2.5-flash")


def get_gemini_api_key() -> str:
    return os.environ.get("GEMINI_API_KEY", "").strip()


def is_live_llm_enabled() -> bool:
    return bool(get_gemini_api_key())


def _call_gemini(
    prompt: str,
    system_instruction: Optional[str] = None,
    response_mime_type: Optional[str] = None,
    temperature: float = 0.2,
    timeout: int = 12,
) -> Dict[str, Any]:
    api_key = get_gemini_api_key()
    if not api_key:
        raise RuntimeError("GEMINI_API_KEY is not configured")

    url = (
        f"https://generativelanguage.googleapis.com/v1beta/models/"
        f"{DEFAULT_GEMINI_MODEL}:generateContent?key={api_key}"
    )

    body: Dict[str, Any] = {
        "contents": [{"role": "user", "parts": [{"text": prompt}]}],
        "generationConfig": {"temperature": temperature},
    }
    if system_instruction:
        body["systemInstruction"] = {"parts": [{"text": system_instruction}]}
    if response_mime_type:
        body["generationConfig"]["responseMimeType"] = response_mime_type

    req = urllib.request.Request(
        url,
        data=json.dumps(body).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )

    start = time.perf_counter()
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        raw = json.loads(resp.read().decode("utf-8"))
    elapsed_ms = int((time.perf_counter() - start) * 1000)

    candidates = raw.get("candidates", [])
    if not candidates:
        raise RuntimeError("Empty response from Gemini API")

    parts = candidates[0].get("content", {}).get("parts", [])
    text = "".join(p.get("text", "") for p in parts).strip()
    return {"text": text, "latency_ms": elapsed_ms, "model": DEFAULT_GEMINI_MODEL}


def _local_clause_distill(draft: str) -> Dict[str, str]:
    """
    Lightweight offline prompt distillation when no external LLM API key is set.
    Condenses verbose modal wrappers and duplicate imperative transitions while
    leaving fenced code blocks intact.
    """
    segments = re.split(r"(```[\s\S]*?```)", draft)
    out = []
    replacements = [
        (r"\bplease make sure (?:that )?you\b", ""),
        (r"\byou should always make sure to\b", "Always"),
        (r"\bit is (?:also )?(?:very )?(?:important|crucial) (?:for you )?to (?:ensure (?:that )?)?\b", "Ensure "),
        (r"\bplease ensure (?:that )?you\b", "Ensure you"),
        (r"\bin order to\b", "to"),
        (r"\bas well as\b", "and"),
        (r"\bmake sure that\b", "ensure"),
        (r"\bwithout any\b", "without"),
    ]

    for seg in segments:
        if seg.startswith("```"):
            out.append(seg)
            continue
        cleaned = seg
        for pattern, repl in replacements:
            cleaned = re.sub(pattern, repl, cleaned, flags=re.IGNORECASE)
        cleaned = re.sub(r"[ \t]{2,}", " ", cleaned)
        cleaned = re.sub(r"\s+([,.;:])", r"\1", cleaned)
        cleaned = re.sub(r"(?:^|\n)[ \t]+", lambda m: "\n" if "\n" in m.group(0) else "", cleaned)
        cleaned = re.sub(r"(^|[.!?]\s+|\n)([a-z])", lambda m: m.group(1) + m.group(2).upper(), cleaned)
        out.append(cleaned)

    refined = "".join(out).strip()
    if len(refined) >= len(draft):
        refined = draft
        rationale = "Draft already concise; retained verified deterministic output"
    else:
        rationale = "Condensed verbose modal wrappers and redundant connectives locally"

    return {
        "refined_prompt": refined,
        "rationale": rationale,
        "provider": "LOCAL_DISTILLER",
    }


def generative_refine(original: str, draft: str, mode: str = "BALANCED") -> Dict[str, Any]:
    """
    Distills a compressed prompt draft using Gemini structured JSON output when
    GEMINI_API_KEY is available, or falls back to local heuristic distillation.
    """
    if not draft or not draft.strip():
        return {
            "refined_prompt": draft,
            "rationale": "Empty draft skipped",
            "provider": "NONE",
        }

    if is_live_llm_enabled():
        system_prompt = (
            "You are a prompt compression optimizer. Rewrite the provided draft prompt to be "
            "as token-efficient and direct as possible while strictly preserving every instruction, "
            "constraint, variable/placeholder, and fenced code block. "
            "Return valid JSON with exact keys: refined_prompt (string) and rationale (string)."
        )
        user_prompt = (
            f"Compression mode: {mode}\n\n"
            f"Original prompt:\n{original}\n\n"
            f"Deterministic draft:\n{draft}"
        )
        try:
            res = _call_gemini(
                prompt=user_prompt,
                system_instruction=system_prompt,
                response_mime_type="application/json",
                temperature=0.1,
            )
            parsed = json.loads(res["text"])
            refined = str(parsed.get("refined_prompt", "")).strip()
            rationale = str(parsed.get("rationale", "Distilled via Gemini structured output")).strip()
            if refined:
                return {
                    "refined_prompt": refined,
                    "rationale": rationale,
                    "provider": f"GEMINI ({res['model']})",
                    "latency_ms": res["latency_ms"],
                }
        except Exception as e:
            fallback = _local_clause_distill(draft)
            fallback["rationale"] = f"Gemini unavailable ({e}); {fallback['rationale']}"
            return fallback

    return _local_clause_distill(draft)


def generate_completion(prompt: str) -> Optional[Dict[str, Any]]:
    """Executes a prompt against Gemini API when GEMINI_API_KEY is set."""
    if not is_live_llm_enabled() or not prompt.strip():
        return None
    try:
        return _call_gemini(prompt=prompt, temperature=0.2, timeout=15)
    except (urllib.error.URLError, TimeoutError, RuntimeError, ValueError):
        return None
