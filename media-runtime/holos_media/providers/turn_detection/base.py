"""Turn-detection interface: decides whether the caller has finished speaking.

Semantic (model-based) endpointing is the single biggest latency lever available (see
docs/technology-stack.md §1) — waiting a fixed silence window costs 200-400ms every turn that a
model predicting "has this person finished their thought?" does not. `MockTurnDetector` uses a fixed
silence window deliberately, as an honest placeholder: Silero VAD plus a semantic model is real
provider work for later in this stage, not something to fake behind this interface.
"""

from __future__ import annotations

from typing import Protocol


class TurnDetector(Protocol):
    def on_frame(self, pcm16: bytes, sequence: int) -> None:
        ...

    def caller_finished(self) -> bool:
        """True once this detector believes the caller has finished their turn."""

    def reset(self) -> None:
        """Called when a new turn begins."""
