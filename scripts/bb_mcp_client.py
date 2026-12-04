"""Lightweight HTTP JSON-RPC client for local Blockbench MCP (http://localhost:3000/bb-mcp)."""

from __future__ import annotations

import json
import urllib.request
from typing import Any, Dict, List, Optional


class BlockbenchMCP:
    def __init__(self, url: str = "http://localhost:3000/bb-mcp"):
        self.url = url
        self.sid: Optional[str] = None
        self._id = 0

    def _post(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        headers = {
            "Content-Type": "application/json",
            "Accept": "application/json, text/event-stream",
        }
        if self.sid:
            headers["mcp-session-id"] = self.sid
        req = urllib.request.Request(self.url, data=data, headers=headers, method="POST")
        with urllib.request.urlopen(req, timeout=60) as resp:
            if not self.sid:
                self.sid = resp.headers.get("mcp-session-id") or resp.headers.get("Mcp-Session-Id")
            body = resp.read().decode("utf-8", errors="replace").strip()
            if not body:
                return {}
            for line in body.splitlines():
                if line.startswith("data:"):
                    return json.loads(line[5:].strip())
            return json.loads(body)

    def connect(self) -> Dict[str, Any]:
        self._id += 1
        res = self._post(
            {
                "jsonrpc": "2.0",
                "id": self._id,
                "method": "initialize",
                "params": {
                    "protocolVersion": "2024-11-05",
                    "capabilities": {},
                    "clientInfo": {"name": "antigravity-boar", "version": "1.0"},
                },
            }
        )
        try:
            self._post({"jsonrpc": "2.0", "method": "notifications/initialized"})
        except Exception:
            pass
        return res

    def list_tools(self) -> List[Dict[str, Any]]:
        self._id += 1
        res = self._post({"jsonrpc": "2.0", "id": self._id, "method": "tools/list", "params": {}})
        return res.get("result", {}).get("tools", [])

    def call(self, name: str, arguments: Optional[Dict[str, Any]] = None) -> Dict[str, Any]:
        self._id += 1
        res = self._post(
            {
                "jsonrpc": "2.0",
                "id": self._id,
                "method": "tools/call",
                "params": {"name": name, "arguments": arguments or {}},
            }
        )
        if "error" in res:
            raise RuntimeError(f"MCP error calling {name}: {res['error']}")
        return res.get("result", {})
