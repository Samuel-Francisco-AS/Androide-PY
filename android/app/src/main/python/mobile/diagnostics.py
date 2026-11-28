"""Persistent native diagnostics for the Androide PY Android runtime."""
from __future__ import annotations
import json
from mobile import _get_bridge

class DiagnosticsError(RuntimeError):
    """Raised when the native diagnostics bridge is unavailable."""

def _decode(method_name: str, *args) -> dict:
    method = getattr(_get_bridge(), method_name, None)
    if method is None:
        raise DiagnosticsError("The Android Bridge does not provide mobile diagnostics yet.")
    try:
        response = json.loads(method(*args))
    except (TypeError, ValueError) as error:
        raise DiagnosticsError("The diagnostics bridge returned invalid JSON.") from error
    if not isinstance(response, dict) or not response.get("ok"):
        raise DiagnosticsError("The diagnostics operation failed.")
    return response

def get_status() -> dict:
    """Return watchdog health and the persistent diagnostics document location."""
    return _decode("getDiagnosticsStatusJson")

def get_recent_events(limit: int = 100) -> list[dict]:
    """Return recent in-memory events; the JSONL document persists across restarts."""
    if isinstance(limit, bool) or not isinstance(limit, int):
        raise TypeError("limit must be an integer.")
    if not 1 <= limit <= 500:
        raise ValueError("limit must be between 1 and 500.")
    return _decode("getRecentDiagnosticEventsJson", limit).get("events", [])
