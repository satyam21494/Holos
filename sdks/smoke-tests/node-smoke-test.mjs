// Real end-to-end proof that the generated Node SDK works, not just that codegen didn't crash:
// runs against a live app instance (see ../export-openapi.sh for how to start one) and asserts a
// real response. Lives outside sdks/node/ deliberately -- generate.sh does `rm -rf node` on every
// regeneration, and a hand-written file inside that directory would be silently deleted with it.
//
// Usage: cd sdks/node && npm install (builds dist/) && node ../smoke-tests/node-smoke-test.mjs
import { AgentControllerApi, Configuration } from "../node/dist/index.js";

const baseUrl = process.env.HOLOS_BASE_URL ?? "http://localhost:8080";
const tenantId = process.env.HOLOS_SMOKE_TENANT ?? "sdk-smoke-tenant";

const config = new Configuration({
  basePath: baseUrl,
  username: "admin",
  password: "admin",
});

const api = new AgentControllerApi(config);

const response = await api.agents(tenantId);

if (response.status !== 200) {
  throw new Error(`Expected 200, got ${response.status}`);
}
if (!Array.isArray(response.data)) {
  throw new Error(`Expected an array body, got ${JSON.stringify(response.data)}`);
}

console.log(`OK: GET /api/v1/tenants/${tenantId}/agents -> 200, ${response.data.length} agent(s)`);

const created = await api.createAgent(tenantId, {
  name: "SDK smoke test agent",
  industry: "FINANCIAL_SERVICES",
});

if (created.status !== 201 && created.status !== 200) {
  throw new Error(`Expected 200/201 from createAgent, got ${created.status}`);
}
if (!created.data.agentId) {
  throw new Error(`Expected an agentId in the response, got ${JSON.stringify(created.data)}`);
}

console.log(`OK: POST /api/v1/tenants/${tenantId}/agents -> ${created.status}, agentId=${created.data.agentId}`);
