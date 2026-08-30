# Local Alertmanager secrets

`slack_webhook_url.txt` is mounted into the `alertmanager` Compose service as
a file-based secret (`/run/secrets/alertmanager_slack_webhook`) — see
`alertmanager.yml`'s `api_url_file`. The committed value is a deliberately
invalid placeholder so `docker compose --profile observability up` boots
cleanly out of the box; Alertmanager will just log a failed Slack delivery
until it's replaced.

**For real local testing**: edit this file in place with a real webhook URL,
then avoid committing that change (`git update-index --skip-worktree
slack_webhook_url.txt` if you want git to stop flagging it as modified).
This is a **local-dev convenience only** — it has nothing to do with how a
real deployment gets its webhook URL. Production sources it from a real
Kubernetes Secret via the same OCI Vault / External Secrets Operator path
`vault.tf`/`infra/k8s/overlays/oci-prod` already use for every other runtime
secret — see `infra/k8s/addons/alertmanager/README.md`.
