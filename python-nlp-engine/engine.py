# ============================================================================
# ILOVETOKENS PYTHON NLP MICROSERVICE SERVER
# High-speed HTTP microservice running on port 5050 (Zero external pip packages)
# ============================================================================

import json
import sys
from http.server import HTTPServer, BaseHTTPRequestHandler
from tokenizer_service import TokenizerService
from llm_client import generative_refine, is_live_llm_enabled

service = TokenizerService()
PORT = 5050

class NlpRequestHandler(BaseHTTPRequestHandler):
    def _set_headers(self, status=200):
        self.send_response(status)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Access-Control-Allow-Origin', '*')
        self.send_header('Access-Control-Allow-Methods', 'GET, POST, OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type')
        self.end_headers()

    def do_OPTIONS(self):
        self._set_headers(204)

    def do_GET(self):
        if self.path in ('/health', '/'):
            self._set_headers(200)
            res = {
                "status": "HEALTHY",
                "service": "ILoveTokens Python NLP & Tokenizer Engine",
                "version": "1.1.0",
                "port": PORT,
                "llm_mode": "LIVE_GEMINI" if is_live_llm_enabled() else "LOCAL_FALLBACK",
                "supported_models": list(TokenizerService.MODEL_PRICING.keys())
            }
            self.wfile.write(json.dumps(res).encode('utf-8'))
        else:
            self._set_headers(404)
            self.wfile.write(json.dumps({"error": "Endpoint not found"}).encode('utf-8'))

    def do_POST(self):
        if self.path == '/api/analyze':
            content_length = int(self.headers.get('Content-Length', 0))
            post_data = self.rfile.read(content_length)

            try:
                payload = json.loads(post_data.decode('utf-8'))
                original = payload.get("original", "")
                compressed = payload.get("compressed", "")
                
                result = service.analyze_optimization(original, compressed)
                self._set_headers(200)
                self.wfile.write(json.dumps(result).encode('utf-8'))
            except Exception as e:
                self._set_headers(400)
                self.wfile.write(json.dumps({"error": str(e)}).encode('utf-8'))

        elif self.path == '/api/refine':
            content_length = int(self.headers.get('Content-Length', 0))
            post_data = self.rfile.read(content_length)

            try:
                payload = json.loads(post_data.decode('utf-8'))
                original = payload.get("original", "")
                draft = payload.get("draft", payload.get("compressed", ""))
                mode = payload.get("mode", "BALANCED")

                refine_res = generative_refine(original, draft, mode)
                self._set_headers(200)
                self.wfile.write(json.dumps(refine_res).encode('utf-8'))
            except Exception as e:
                self._set_headers(400)
                self.wfile.write(json.dumps({"error": str(e)}).encode('utf-8'))

        elif self.path == '/api/simulate':
            content_length = int(self.headers.get('Content-Length', 0))
            post_data = self.rfile.read(content_length)

            try:
                payload = json.loads(post_data.decode('utf-8'))
                original = payload.get("original", "")
                compressed = payload.get("compressed", "")
                target_model = payload.get("model", "gpt-4o")
                
                sim_res = service.simulate_target_ai(original, compressed, target_model)
                self._set_headers(200)
                self.wfile.write(json.dumps(sim_res).encode('utf-8'))
            except Exception as e:
                self._set_headers(400)
                self.wfile.write(json.dumps({"error": str(e)}).encode('utf-8'))

        else:
            self._set_headers(404)
            self.wfile.write(json.dumps({"error": "Endpoint not found"}).encode('utf-8'))

    def log_message(self, format, *args):
        # Quiet format for terminal output
        sys.stderr.write(f"[ILoveTokens-Python] {args[0]} {args[1]} -> {args[2]}\n")

def run(server_class=HTTPServer, handler_class=NlpRequestHandler):
    server_address = ('', PORT)
    httpd = server_class(server_address, handler_class)
    print(f"=========================================================")
    print(f"  ILoveTokens Python NLP Engine running on http://localhost:{PORT}")
    print(f"  Health Check: http://localhost:{PORT}/health")
    print(f"=========================================================")
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("\nStopping Python NLP Engine...")
        httpd.server_close()

if __name__ == '__main__':
    run()
