# Alertmanager (E1)

Real, boot-tested routing tree — see `infra/observability/alertmanager.yml` for the config
itself and `docs/production-launch-roadmap.md`'s E1 entry for how it was verified live (Prometheus
discovering the target, a synthetic `severity=critical` alert correctly routing to `slack-critical`
and attempting real HTTP delivery). This directory is the same routing tree wired for the cluster
path instead of `docker compose`.

## Not enabled by default

Not in `infra/k8s/addons/prometheus-operator/kustomization.yaml`'s resource list. Standing up an
Alertmanager instance is a real, standing new component — same "don't make this a silent new
prerequisite" precedent `vault.tf`/C2 set. Add `../alertmanager` to whichever overlay's
`kustomization.yaml` should run it once a real Slack (or PagerDuty/Opsgenie) destination exists.

## If the cluster already runs a shared Alertmanager

Skip this directory. Use that platform's own `AlertmanagerConfig` CRD instead to add this app's
routing without owning a new instance. Verify its exact schema against the *live* cluster's
installed CRD version first — it moved from `v1alpha1` to `v1beta1` across prometheus-operator
releases, which is exactly why this addon doesn't use it: `configSecret` on the base `Alertmanager`
CRD has been stable for much longer.

## Wiring the config

`alertmanager.yaml`'s `configSecret: bank-voice-agent-secrets` points at the **same** Secret
`infra/k8s/base/external-secret.yaml` / `infra/k8s/overlays/oci-prod/oci-external-secret.yaml`
already produce from the Vault/Secrets-Manager JSON blob (`vault.tf`'s `app_secrets`) — no new
ExternalSecret, no new secret-delivery mechanism. It needs exactly one additional key:

```
alertmanager.yaml: <the full contents of infra/observability/alertmanager.yml,
                     with each `api_url_file: /run/secrets/...` line replaced by
                     `api_url: <the real Slack webhook URL>` — there's no file-mount
                     path here, the whole rendered config already lives inside a Secret>
```

Add that key/value to whatever `app_secrets` map is passed to `terraform apply`
(`TF_VAR_app_secrets` / a CI secret — never `terraform.tfvars`), same as every other runtime
credential this repo manages.

## Verifying

```bash
kubectl -n bank-voice-agent get alertmanager bank-voice-agent
kubectl -n bank-voice-agent port-forward svc/alertmanager-bank-voice-agent 9093:9093
# then, same checks used to verify this locally:
curl -s localhost:9090/api/v1/alertmanagers   # from a port-forwarded Prometheus
curl -s localhost:9093/api/v2/alerts
```

**Honestly unverified without live cluster access**: an actual `kubectl apply`, and confirming
prometheus-operator's Alertmanager controller renders `configSecret`'s content into a running
Alertmanager pod that this app's real `Prometheus`/`PrometheusRule` resources talk to. Genuinely
blocked on the same "no live OCI/cluster credentials" basis as B1/C2.
