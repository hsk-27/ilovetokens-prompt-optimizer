# ============================================================================
# ILOVETOKENS PYTHON NLP TEST SUITE
# ============================================================================

from tokenizer_service import TokenizerService
from llm_client import generative_refine

def run_tests():
    service = TokenizerService()
    print("Testing Tokenizer & Semantic Retention Engine...")

    original_text = (
        "Hello! You are an advanced AI assistant. Please kindly note that it is extremely "
        "important for you to always provide high-quality code. In order to ensure that the code "
        "is of the highest possible quality, please make sure that you follow best practices at all times. "
        "When writing code in Java, Spring Boot, or Python, please ensure that you include proper comments."
    )

    compressed_text = (
        "Role: AI coding assistant. Provide high-quality, production-ready code. "
        "Follow best practices. For Java, Spring Boot, and Python, include proper comments."
    )

    result = service.analyze_optimization(original_text, compressed_text)
    print("Analysis Result:", result)

    assert result["original_tokens"] > result["compressed_tokens"], "Compression should reduce tokens"
    assert result["tokens_saved"] > 25, "Expected significant token reduction"
    assert result["compression_ratio"] >= 0.35, f"Expected >= 35% reduction, got {result['compression_ratio']}"
    assert result["semantic_retention_score"] >= 0.70, f"Expected high semantic retention, got {result['semantic_retention_score']}"

    refine_res = generative_refine(
        original_text,
        "Please make sure that you follow best practices in order to ensure clean code."
    )
    assert refine_res["refined_prompt"] == "Follow best practices to ensure clean code."
    assert refine_res["provider"]

    sim_res = service.simulate_target_ai(original_text, compressed_text, "gpt-4o")
    assert sim_res["fidelity_score"] >= 0.90
    assert sim_res["execution_mode"] in ("DETERMINISTIC_SIM", "LIVE_GEMINI")

    print("ALL PYTHON TOKENIZER & SEMANTIC TESTS PASSED (100%)!")

if __name__ == '__main__':
    run_tests()
