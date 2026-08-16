"""Entrypoint: `python -m holos_media.server`."""

from __future__ import annotations

import logging
import os
import signal
from concurrent import futures

import grpc
from grpc_reflection.v1alpha import reflection

from holos_media.proto import media_pb2, media_pb2_grpc
from holos_media.session import MediaRuntimeServicer

log = logging.getLogger("holos_media.server")


def serve() -> None:
    logging.basicConfig(level=logging.INFO)
    port = os.environ.get("MEDIA_RUNTIME_PORT", "50061")

    server = grpc.server(futures.ThreadPoolExecutor(max_workers=10))
    media_pb2_grpc.add_MediaRuntimeServicer_to_server(MediaRuntimeServicer(), server)

    service_names = (
        media_pb2.DESCRIPTOR.services_by_name["MediaRuntime"].full_name,
        reflection.SERVICE_NAME,
    )
    reflection.enable_server_reflection(service_names, server)

    server.add_insecure_port(f"[::]:{port}")
    server.start()
    log.info("holos media runtime listening on port %s", port)

    def _stop(*_args) -> None:
        log.info("shutting down")
        server.stop(grace=5)

    signal.signal(signal.SIGTERM, _stop)
    signal.signal(signal.SIGINT, _stop)
    server.wait_for_termination()


if __name__ == "__main__":
    serve()
