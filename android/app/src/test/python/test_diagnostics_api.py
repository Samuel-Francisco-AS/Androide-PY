import json
import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "../../main/python")))
from mobile import configure
from mobile.diagnostics import DiagnosticsError, get_recent_events, get_status

class FakeDiagnosticsBridge:
    def getDiagnosticsStatusJson(self):
        return json.dumps({"ok": True, "monitoring": True, "log_directory": "Documents/AndroidePY/diagnostics"})
    def getRecentDiagnosticEventsJson(self, limit):
        return json.dumps({"ok": True, "events": [{"event": "capture.start_requested"}][:limit]})

class DiagnosticsApiTest(unittest.TestCase):
    def setUp(self):
        configure(FakeDiagnosticsBridge())
    def test_status_exposes_persistent_document_location(self):
        self.assertEqual(get_status()["log_directory"], "Documents/AndroidePY/diagnostics")
    def test_recent_events_are_returned(self):
        self.assertEqual(get_recent_events()[0]["event"], "capture.start_requested")
    def test_limit_validation(self):
        with self.assertRaises(TypeError): get_recent_events(True)
        with self.assertRaises(ValueError): get_recent_events(501)
    def test_missing_bridge_method_is_reported(self):
        class IncompleteBridge: pass
        configure(IncompleteBridge())
        with self.assertRaises(DiagnosticsError): get_status()

if __name__ == "__main__":
    unittest.main()
