# ============================================================================
# ILOVETOKENS END-TO-END VERIFICATION & ALGORITHM TEST SUITE
# ============================================================================

import urllib.request
import json
import time
import sys

JAVA_URL = "http://localhost:8080"
PYTHON_URL = "http://localhost:5050"

def post_json(url, data):
    req = urllib.request.Request(
        url,
        data=json.dumps(data).encode('utf-8'),
        headers={'Content-Type': 'application/json'}
    )
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode('utf-8'))

def get_json(url):
    req = urllib.request.Request(url)
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode('utf-8'))

def run_tests():
    print("=" * 70)
    print("  ILOVETOKENS COMPLETE SUITE INTEGRATION & ALGORITHM VERIFICATION")
    print("=" * 70)

    # 1. Health Checks
    print("\n[TEST 1] Verifying Service Health Endpoints...")
    java_status = get_json(f"{JAVA_URL}/api/status")
    print(f"  * Java Gateway: {java_status.get('status')} (Virtual Threads: {java_status.get('virtualThreads')})")
    assert java_status.get('status') == 'ACTIVE'

    py_status = get_json(f"{PYTHON_URL}/health")
    print(f"  * Python NLP Engine: {py_status.get('status')} (Supported Models: {len(py_status.get('supported_models'))})")
    assert py_status.get('status') == 'HEALTHY'

    # 2. Template Fetching
    print("\n[TEST 2] Fetching Database Prompt Templates...")
    templates_res = get_json(f"{JAVA_URL}/api/templates")
    templates = templates_res.get('templates', [])
    print(f"  * Loaded {len(templates)} templates from SQL schema")
    assert len(templates) >= 5, f"Expected at least 5 templates, found {len(templates)}"

    print("\n[TEST 2b] Verifying Python Generative Refine Endpoint (/api/refine)...")
    refine_res = post_json(f"{PYTHON_URL}/api/refine", {
        "original": "Please make sure that you always write clean modular code.",
        "draft": "Please make sure that you write clean modular code.",
        "mode": "BALANCED"
    })
    assert "refined_prompt" in refine_res and refine_res["refined_prompt"]

    # 3. Test Template 1: Bloated Enterprise System Prompt
    print("\n[TEST 3] Optimizing Template 1 (Bloated System Prompt)...")
    t1 = next(t for t in templates if t['templateId'] == 'TEMP-01')
    res1 = post_json(f"{JAVA_URL}/api/compress", {
        "title": "T1: System Prompt",
        "prompt": t1['rawPrompt'],
        "mode": "BALANCED",
        "removeFluff": True,
        "enableGraphCentrality": True,
        "minifyWhitespace": True,
        "minifyCode": True,
        "pruneFewShot": True
    })
    print(f"  * Tokens: {res1['originalTokens']} -> {res1['compressedTokens']} ({res1['compressionRatio']*100:.1f}% reduction)")
    print(f"  * Semantic Retention: {res1['semanticScore']*100:.1f}%")
    print(f"  * Transformations Applied: {len(res1['transformations'])}")
    print(f"  * Agent Strategy: {res1.get('strategy')} ({res1.get('agentIterations')} iter)")
    assert res1['tokensSaved'] > 0
    assert res1['semanticScore'] >= 0.75
    assert len(res1.get('agentTrace', [])) >= 2, "Agent trace steps should be recorded"

    # 4. Test Template 4: Java Code Review (Code Minification)
    print("\n[TEST 4] Optimizing Template 4 (Code Minifier AST/Regex Engine)...")
    t4 = next(t for t in templates if t['templateId'] == 'TEMP-04')
    res4 = post_json(f"{JAVA_URL}/api/compress", {
        "title": "T4: Code Review",
        "prompt": t4['rawPrompt'],
        "mode": "BALANCED",
        "removeFluff": True,
        "enableGraphCentrality": True,
        "minifyWhitespace": True,
        "minifyCode": True,
        "pruneFewShot": True
    })
    print(f"  * Tokens: {res4['originalTokens']} -> {res4['compressedTokens']} ({res4['compressionRatio']*100:.1f}% reduction)")
    print(f"  * Transformations: {res4['transformations']}")
    assert any("Code Minifier" in tr for tr in res4['transformations']), "Code Minifier transformation should be triggered"
    assert "SecurityConfiguration.java" not in res4['compressedPrompt'], "Docstrings/comments should be stripped"

    # 5. Test Template 5: Few-Shot Data Extraction Pruner
    print("\n[TEST 5] Optimizing Template 5 (Few-Shot Exemplar Pruning)...")
    t5 = next(t for t in templates if t['templateId'] == 'TEMP-05')
    res5 = post_json(f"{JAVA_URL}/api/compress", {
        "title": "T5: Few-Shot",
        "prompt": t5['rawPrompt'],
        "mode": "BALANCED",
        "removeFluff": True,
        "enableGraphCentrality": False, # Isolate few-shot pruning
        "minifyWhitespace": True,
        "minifyCode": False,
        "pruneFewShot": True
    })
    print(f"  * Tokens: {res5['originalTokens']} -> {res5['compressedTokens']} ({res5['compressionRatio']*100:.1f}% reduction)")
    print(f"  * Transformations: {res5['transformations']}")
    assert any("Few-Shot Pruner" in tr for tr in res5['transformations']), "Few-Shot Pruner should be triggered"
    assert "Redis caching layer" in res5['compressedPrompt'], "Final active query exemplar must be preserved"

    # 6. Test Target AI Simulation Endpoint
    print("\n[TEST 6] Testing Target AI Simulator Endpoint (/api/simulate)...")
    sim_res = post_json(f"{JAVA_URL}/api/simulate", {
        "originalPrompt": t1['rawPrompt'],
        "compressedPrompt": res1['compressedPrompt'],
        "model": "gpt-4o"
    })
    print(f"  * Target Model: {sim_res['model_name']}")
    print(f"  * Fidelity Match: {sim_res['fidelity_score']*100:.1f}%")
    print(f"  * Prefill Speedup: {sim_res['latency_reduction_pct']}%")
    assert sim_res['fidelity_score'] >= 0.98

    # 7. Test Graph Centrality Node Overrides (forceKeep / forcePrune)
    print("\n[TEST 7] Testing Interactive Graph Node Overrides...")
    res_override = post_json(f"{JAVA_URL}/api/compress", {
        "title": "T1: Override Test",
        "prompt": t1['rawPrompt'],
        "mode": "BALANCED",
        "forceKeepNodes": [0],
        "forcePruneNodes": [1]
    })
    spans = res_override['sentenceSpans']
    print(f"  * Total Spans: {len(spans)}")
    if len(spans) > 1:
        s0 = next((s for s in spans if s['id'] == 0), None)
        s1 = next((s for s in spans if s['id'] == 1), None)
        if s0:
            assert s0['kept'] == True, "Node 0 should be forced kept"
        if s1:
            assert s1['kept'] == False, "Node 1 should be forced pruned"
        print("  * forceKeepNodes and forcePruneNodes correctly enforced!")

    # 8. Cumulative SQL Stats
    print("\n[TEST 8] Checking Cumulative ACID SQL Stats...")
    stats = get_json(f"{JAVA_URL}/api/stats")
    print(f"  * Total Jobs in Ledger: {stats.get('totalJobs')}")
    print(f"  * Total Tokens Saved: {stats.get('totalTokensSaved')}")
    print(f"  * Avg Compression Ratio: {stats.get('avgCompressionRatio')}%")
    assert stats.get('totalJobs') > 0

    print("\n" + "=" * 70)
    print("  ALL 8 INTEGRATION TESTS PASSED SUCCESSFULLY! (100% OPERATIONAL)")
    print("=" * 70)

if __name__ == '__main__':
    run_tests()
