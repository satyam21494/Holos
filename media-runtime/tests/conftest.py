from __future__ import annotations

from concurrent import futures

import grpc
import pytest

from holos_media.proto import media_pb2_grpc
from holos_media.session import MediaRuntimeServicer


@pytest.fixture
def grpc_channel():
    server = grpc.server(futures.ThreadPoolExecutor(max_workers=4))
    media_pb2_grpc.add_MediaRuntimeServicer_to_server(MediaRuntimeServicer(), server)
    port = server.add_insecure_port("127.0.0.1:0")
    server.start()

    channel = grpc.insecure_channel(f"127.0.0.1:{port}")
    yield channel

    channel.close()
    server.stop(grace=None)
