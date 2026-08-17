"""Real end-to-end proof that the generated Python SDK works, not just that codegen didn't crash:
runs against a live app instance (see ../export-openapi.sh for how to start one) and asserts a real
response. Lives outside sdks/python/ deliberately -- generate.sh does `rm -rf python` on every
regeneration, and a hand-written file inside that directory would be silently deleted with it.

Usage: pip install -e sdks/python && python sdks/smoke-tests/python_smoke_test.py
"""

import os

from holos_sdk import ApiClient, Configuration
from holos_sdk.api.agent_controller_api import AgentControllerApi
from holos_sdk.models.agent_definition_create_request import AgentDefinitionCreateRequest

base_url = os.environ.get("HOLOS_BASE_URL", "http://localhost:8080")
tenant_id = os.environ.get("HOLOS_SMOKE_TENANT", "sdk-smoke-tenant")

configuration = Configuration(host=base_url, username="admin", password="admin")

with ApiClient(configuration) as client:
    api = AgentControllerApi(client)

    agents = api.agents(tenant_id)
    assert isinstance(agents, list), f"Expected a list, got {agents!r}"
    print(f"OK: GET /api/v1/tenants/{tenant_id}/agents -> 200, {len(agents)} agent(s)")

    created = api.create_agent(
        tenant_id,
        AgentDefinitionCreateRequest(name="Python SDK smoke test agent", industry="FINANCIAL_SERVICES"),
    )
    assert created.agent_id, f"Expected an agent_id in the response, got {created!r}"
    print(f"OK: POST /api/v1/tenants/{tenant_id}/agents -> 201, agentId={created.agent_id}")
