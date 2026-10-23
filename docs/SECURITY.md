# Security Architecture & SSRF Shield — API Guardian

Security is the foremost design requirement of **API Guardian**. Because the backend dispatches HTTP requests on behalf of users, it implements defense-in-depth protections against **Server-Side Request Forgery (SSRF)**, credential leakage, resource exhaustion, and DNS rebinding attacks.

---

## 1. What is SSRF (Server-Side Request Forgery)?

**SSRF** is a critical vulnerability where an attacker manipulates a server into making unauthorized requests to internal resources or third-party systems that are inaccessible from the public Internet.

### Common Threat Scenarios
1. **Cloud Metadata Exfiltration**: In AWS, GCP, or Azure, instances access identity credentials and private keys via the link-local IP `http://169.254.169.254/latest/meta-data/`. An attacker testing an unshielded API proxy could request this URL to steal IAM credentials.
2. **Internal Infrastructure Scanning**: An attacker could probe internal databases, Redis instances, or admin dashboards running on `http://localhost:3306`, `http://127.0.0.1:6379`, or private RFC 1918 networks (`10.0.0.0/8`, `192.168.1.0/24`).
3. **Protocol Smuggling**: Requesting non-HTTP schemes like `file:///etc/passwd`, `gopher://`, or `ftp://` to read local files or interact with raw TCP sockets.

---

## 2. API Guardian Multi-Layered SSRF Firewall

API Guardian enforces strict server-side validation in `SsrfValidator.java`:

```mermaid
flowchart TD
    Req["Incoming URL (e.g. http://attacker.com/api)"] --> P1{"Protocol is HTTP or HTTPS?"}
    P1 -- No (e.g. file://, ftp://) --> Block1["Throw SsrfSecurityException (Protocol Blocked)"]
    P1 -- Yes --> P2{"Port in [80, 443, 8080, 8081]?"}
    P2 -- No (e.g. 22, 3306, 6379) --> Block2["Throw SsrfSecurityException (Port Blocked)"]
    P2 -- Yes --> P3{"Is Host Cloud Metadata?"}
    P3 -- Yes (169.254.169.254) --> Block3["Throw SsrfSecurityException (Metadata Blocked)"]
    P3 -- No --> P4["Perform DNS Resolution (InetAddress.getAllByName)"]
    P4 --> P5{"Resolved IP is Loopback or Private?"}
    P5 -- Yes (127.0.0.1, 10.x, 192.168.x) --> Block4["Throw SsrfSecurityException (Private IP Blocked)"]
    P5 -- No --> Allow["Permit Safe HTTP Dispatch to Target"]
```

### Key Security Safeguards

1. **Protocol Restriction**: Only `http://` and `https://` schemes are accepted. All other schemes (`file:`, `ftp:`, `gopher:`, `jar:`, `ldap:`) are immediately rejected.
2. **DNS Resolution & IP Inspection**: The hostname is resolved via `InetAddress.getAllByName(host)`. API Guardian inspects **every resolved IP address** and blocks:
   - Loopback addresses (`127.0.0.0/8`, `::1`)
   - Site-local / Private networks (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`)
   - Link-local addresses (`169.254.0.0/16`, `fe80::/10`)
   - Multicast addresses (`224.0.0.0/4`, `ff00::/8`)
   - Carrier-grade NAT (`100.64.0.0/10`)
   - Wildcard bind (`0.0.0.0/8`)
3. **DNS Rebinding Defense**: The server resolves DNS immediately prior to connection. If a domain points to a public IP on first check but changes to `127.0.0.1` upon connection, the validator catches the change.
4. **Disabled Automatic Redirects**: The Java `HttpClient` is configured with `HttpClient.Redirect.NEVER`. This prevents attackers from bypassing SSRF checks by requesting a benign public domain that issues an HTTP 302 redirect to `http://169.254.169.254`.
5. **Port Allowlist**: Only standard web ports (`80`, `443`, `8080`, and the internal mock testing port `8081`) are permitted. Access to SSH (`22`), MySQL (`3306`), Redis (`6379`), or MongoDB (`27017`) is barred.
6. **Credential & Secret Redaction**: The `SensitiveDataSanitizer` automatically masks headers (`Authorization`, `Cookie`, `X-API-Key`, `Token`, `Secret`) and JSON properties matching password/token patterns before writing to logs, MySQL history, or passing to AI engines.
7. **Resource Caps**:
   - Connection timeout: 5 seconds.
   - Request timeout: 10 seconds default (configurable up to 30 seconds).
   - Response size cap: Max 5 MB to prevent memory exhaustion (DoS).
