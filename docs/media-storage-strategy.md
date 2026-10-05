# Media storage strategy

Two unrelated kinds of media exist in this repository. They have different owners and different answers.

## 1. Marketing and demo media (shipped in the app)

| Item | Size | Where |
| --- | --- | --- |
| 20 recorded Voice Lab replays (10 industries × light/dark) | about 47 MB | `src/main/resources/static/assets/voice-replays/*.mp4` |
| Home page network loop | about 7 MB | `src/main/resources/static/assets/holos-network.mp4` |

They are referenced dynamically (`voice-replays.js` builds the file name from the selected industry and theme), so a
text search for the file names will not find them: do not delete them as unreferenced.

**Decision for the current testing stage: keep them in the repository and the jar.** One artifact, same origin, no
extra infrastructure, no CORS or CSP changes, and the demo page works offline. The cost is a jar and image roughly
55 MB larger than the code needs.

**Move them to object storage + CDN when any of these is true:** the image size slows deploys or cold starts in a way
you can measure; more than a handful of additional recordings are added; or marketing needs to replace a recording
without a release.

**How to move them (no code change needed):**

1. Upload `voice-replays/` to a public bucket behind a CDN, keeping the `<industry>-<light|dark>.mp4` names.
2. Add `<meta name="holos-replay-base" content="https://cdn.example.com/voice-replays/">` to
   `voice-demo.html`. `voice-replays.js` reads it and falls back to `/assets/voice-replays/` when absent.
3. Allow the CDN origin in the `media-src` directive of any Content-Security-Policy the deployment sets (none is set in
   this repository's Caddy or Spring configuration today, so a proxy or CDN in front is the place to check).
4. Once verified, remove the files from `static/assets/voice-replays/` and rebuild.

`holos-network.mp4` is referenced directly by the home page and should move with it only if it is moved deliberately.

## 2. Call recordings (customer data)

Holos does **not** store call audio. It stores recording *metadata* (`call_recording_metadata`: provider, provider
recording id, `storageUri`, duration, whether consent was captured) when the telephony provider calls the recording
webhook (`POST /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings`). The audio lives wherever the provider put it
(Twilio, Exotel) or wherever the `storageUri` points.

- Recording is off unless `CALL_RECORDING_ENABLED=true`; retention defaults to `RECORDING_RETENTION=365d`
  (`application.yml`). Retention applies to the metadata Holos holds; deleting the audio is the provider's or the
  bucket's own lifecycle rule, and **no rule is configured by this repository**.
- If recordings are later copied into Holos-owned storage, that bucket needs private access only, encryption at rest, a
  lifecycle rule matching `RECORDING_RETENTION`, and the data-subject deletion path in
  `docs/dpdp-cert-in-readiness.md` extended to delete the object, not only the row.
- Until then, treat the provider account as the system of record for audio and configure its retention to match.
