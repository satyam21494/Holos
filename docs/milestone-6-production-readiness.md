# Milestone 6: Production Readiness

This milestone separates production infrastructure from application code and adds the operational skeleton needed for a banking-grade deployment.

## Repository Layout

```text
src/                     Spring Boot application code
infra/docker-compose.yml Local app, PostgreSQL, Redis, Kafka-compatible Redpanda
infra/k8s/base/          Kubernetes manifests and kustomization
infra/oci/terraform/     OCI infrastructure skeleton
infra/observability/     Prometheus and Grafana local monitoring
.github/workflows/ci.yml CI validation for app, container, Compose, Terraform
```

## Local Production-Like Stack

Start dependencies:

```bash
docker compose -f infra/docker-compose.yml up -d postgres redis redpanda
SPRING_PROFILES_ACTIVE=docker mvn spring-boot:run
```

Start app and observability together:

```bash
docker compose -f infra/docker-compose.yml --profile app --profile observability up --build
```

Useful URLs:

```text
App:        https://holos.co.in
Dashboard:  https://holos.co.in/admin/dashboard
Prometheus: http://localhost:9090
Grafana:    http://localhost:3000
```

Grafana local credentials are `admin` / `admin`; change them outside local development.

## Kubernetes

Shared Kubernetes manifests live in:

```text
infra/k8s/base
```

For OCI production, configure the OCI values and apply the OKE foundation:

```bash
cp infra/oci/production.env.example infra/oci/production.env
cp infra/oci/terraform/terraform.tfvars.example infra/oci/terraform/terraform.tfvars
terraform -chdir=infra/oci/terraform init
terraform -chdir=infra/oci/terraform plan -var-file=terraform.tfvars
terraform -chdir=infra/oci/terraform apply -var-file=terraform.tfvars
kubectl apply -k infra/k8s/overlays/oci-prod
```

Before applying the OCI overlay:

1. Use OCI Vault or an approved secrets platform for production runtime secrets.
2. Replace the image `ghcr.io/holos/bank-voice-agent:latest` with the image published to your registry.
3. Configure DNS and TLS for `holos.co.in`.
4. Point PostgreSQL, Redis, and Kafka values to managed/private endpoints.
5. Create the `bank-voice-agent-tls` secret before applying the OCI LoadBalancer service.

Render the shared base only for inspection; deploy production through the OCI overlay:

```bash
kubectl kustomize infra/k8s/base
kubectl kustomize infra/k8s/overlays/oci-prod
```

Included Kubernetes controls:

- Deployment with rolling update, readiness, and liveness probes.
- Service and ingress for API/webhook traffic.
- HorizontalPodAutoscaler.
- PodDisruptionBudget.
- Non-root container security context.
- Read-only root filesystem with `/tmp` emptyDir.
- NetworkPolicy skeleton.
- Prometheus scrape annotations.
- OCI LoadBalancer annotations for public HTTPS and WebSocket traffic.
- Kafka outbox relay enabled through `OUTBOX_RELAY_ENABLED=true`.
- Redis-backed active call session cache enabled through `SESSION_REDIS_ENABLED=true`.

## Terraform

OCI Terraform lives in:

```text
infra/oci/terraform
```

It includes the OCI VCN and OKE foundation, private worker subnet, public service subnet, and OCI Streaming integration point.

```bash
terraform -chdir=infra/oci/terraform fmt
terraform -chdir=infra/oci/terraform init -backend=false
terraform -chdir=infra/oci/terraform validate
```

Recommended modules:

- OCI VCN and regional subnets
- Oracle Kubernetes Engine
- OCI PostgreSQL Database service
- OCI Cache for Redis
- OCI Streaming with Kafka compatibility
- Observability
- OCI Vault and certificate management

See [OCI Production Environment](</Users/satyamsingh/Documents/AI Voice Agents/infra/oci/README.md>) for the deployment flow.

## Logging And Metrics

Logging:

- Logs include `correlationId` from `X-Correlation-Id`.
- PII logging is disabled by policy config.
- Application and root log levels are environment-driven.

Metrics:

- Actuator health: `/actuator/health`
- Readiness: `/actuator/health/readiness`
- Liveness: `/actuator/health/liveness`
- Prometheus scrape: `/actuator/prometheus`
- Metrics are tagged with `application` and `environment`.

Durable state:

- `outbox_events` stores workflow/audit events before Kafka publishing.
- `call_sessions` stores active/completed call status, intent, handoff state, and handling time inputs.
- `call_transcript_entries` stores redacted transcript lines.
- `call_recording_metadata` stores recording provider metadata and storage URI references.
- Redis stores hot active session memory; PostgreSQL remains the durable source.

For OCI production, use OCI PostgreSQL, OCI Cache, and OCI Streaming/private Kafka-compatible endpoints.

## CI/CD

GitHub Actions now checks:

- Maven tests.
- Maven package.
- Docker image build.
- Docker Compose config validity.
- Terraform fmt/init/validate.

Production deployment should add:

- Image push to a private registry.
- SBOM and vulnerability scanning.
- Kubernetes deployment with environment approval.
- Smoke tests against `/actuator/health/readiness`.
- OCI Streaming topic provisioning for `bank-voice-agent.audit-events`.

## Production Security Checklist

Before a real bank launch:

- Force provider webhook validation.
- Store secrets in a cloud secrets manager, not Kubernetes YAML.
- Use OCI Vault or an approved secrets integration to sync runtime values into Kubernetes.
- Rotate app, provider, and bank-integration credentials on a defined cadence.
- Use private networking for PostgreSQL, Redis, Kafka, and bank APIs.
- Encrypt data at rest and in transit.
- Add WAF and DDoS protection for public webhook ingress.
- Use mTLS or private links for core banking APIs.
- Add durable call-session storage instead of in-memory completed-call history.
- Add centralized log retention with PII redaction.
- Add alerting for high escalation rate, failed verification spikes, provider webhook failures, DB pool saturation, and Kafka lag.
- Add alerting for outbox rows stuck in `PENDING` or `FAILED`.
- Run threat modeling and compliance review for PCI DSS, GLBA, SOC 2, RBI/region-specific rules, and call-recording consent.
