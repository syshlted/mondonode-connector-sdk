# Known Issues — mondonode-connector-sdk

Severity: **High** | **Medium** | **Low**
Status: **Open** | **Deferred** (named initiative) | **Accepted risk**

---

## Security

### Desktop private key stored unencrypted on disk

**Severity:** High
**Status:** Open
**Tracking:** Security scan 2026-05-11

**Description:**
On the Desktop (JVM) target, `KeyStorage.desktop.kt` writes the EC private key to
`~/.mn_connector_sdk/priv.der.b64` as a plain base64-encoded DER file. No encryption
is applied; file permissions are inherited from the OS default (typically `0644` or
`0600` depending on umask). On shared or multi-user systems, the key may be readable
by any process running as the same user.

**Risk:**
High. Any process or user with read access to `~/.mn_connector_sdk/` can extract the
private key and sign arbitrary challenge nonces, impersonating the connector client
to any MondoNode host it is paired with. On personal single-user desktops with a
restrictive umask the practical risk is lower, but it is a fundamental gap in the
key-at-rest security model.

**Resolution:**
Use a platform-appropriate secret store:
- **Linux**: `libsecret` (GNOME Keyring / KWallet) via the
  `org.freedesktop.Secret` D-Bus API; fall back to `~/.config/mondonode/` with
  `chmod 600` and a user-prompted encryption passphrase.
- **macOS**: Keychain Services (`SecItemAdd` / `SecItemCopyMatching`).
- **Windows**: DPAPI (`CryptProtectData`).

A KMP `expect/actual` seam for `PlatformKeyProtection` already exists for Android
(which uses Android Keystore). The gap is the desktop actual. Until this is fixed,
advise desktop users to ensure `~/.mn_connector_sdk/` is not world-readable.

---

### Hostname verification disabled in TLS fingerprint pinning

**Severity:** Medium
**Status:** Accepted risk — intentional design for fingerprint-pinned self-signed certs
**Tracking:** Security scan 2026-05-11

**Description:**
`HttpClientFactory.android.kt` (and the equivalent Desktop factory) sets
`hostnameVerifier { _, _ -> true }` when doing certificate fingerprint pinning.
This disables hostname verification entirely, relying on the SHA-256 fingerprint
as the sole identity check.

**Risk:**
Low in the intended deployment model. The connector plugin uses a self-signed
certificate; traditional hostname verification would always fail for a self-signed
cert unless the CA is pre-installed. The fingerprint pin is a stronger identity
check than hostname verification alone because it pins the exact certificate rather
than trusting any cert from a CA that happens to cover the hostname.

The residual risk: if the pinned certificate's private key is leaked, an attacker
with that key could MITM the connection since there is no hostname binding. Standard
TLS with a valid CA cert and hostname verification would provide an additional check
in that scenario.

**Resolution:**
Accepted risk in the self-signed cert deployment model. If the CA infrastructure
work (see `mondonode-plugin-connector/KNOWN_ISSUES.md`) is completed and
certificates are issued from a proper CA, re-enable hostname verification alongside
fingerprint pinning for defence in depth. The `FingerprintTrustManager`
implementation should be updated at that point to perform both checks.
