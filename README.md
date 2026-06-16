# SecureBank — DevSecOps CI/CD Demo

A minimal Java Spring Boot REST API deployed through a full DevSecOps pipeline,
built only with the tools in the CICD Sandbox Environment: Gitea, Jenkins, Maven,
Docker, and a single-node Kubernetes cluster.

## What this demonstrates

Security is shifted left and enforced as automated gates at every stage:

| Stage              | Tool                          | Purpose                                  |
|---------------------|-------------------------------|-------------------------------------------|
| Source control       | Gitea                         | Versioned, auditable source              |
| Build & unit test     | Maven                         | Compile + run tests                      |
| SAST                 | SpotBugs (Maven plugin)        | Static code analysis for bug patterns    |
| SCA                  | OWASP Dependency-Check          | Scans dependencies for known CVEs        |
| Containerize          | Docker (multi-stage, non-root) | Minimal, hardened runtime image          |
| Image scan            | Trivy                          | Blocks HIGH/CRITICAL CVEs in the image   |
| Registry              | Local Docker registry           | Stores scanned, approved images          |
| Deploy                | Kubernetes                     | Runs hardened pod (non-root, read-only FS, dropped capabilities, resource limits, NetworkPolicy) |
| DAST                  | OWASP ZAP baseline scan         | Runtime vulnerability scan of the live endpoint |
| Secrets                | Jenkins Credentials Store       | Gitea/registry creds never hardcoded in pipeline code |

Every security tool is wired as a **pipeline stage that can fail the build**, not
just a report nobody reads.

## Project layout

```
securebank-app/
├── src/main/java/.../SecurebankApplication.java
├── src/main/java/.../BankController.java        (3 endpoints: /health, /api/balance/{user}, /api/accounts)
├── src/test/java/.../BankControllerTest.java
├── src/main/resources/application.properties
├── pom.xml                  (SpotBugs + Dependency-Check plugins wired in)
├── Dockerfile                (multi-stage, non-root, healthcheck)
├── .dockerignore
├── .gitignore
├── k8s/
│   ├── deployment.yaml       (security context, resource limits, probes)
│   ├── service.yaml
│   └── networkpolicy.yaml
├── Jenkinsfile                (the full pipeline)
└── setup-sandbox.sh           (one-time sandbox prep)
```

## How to run it

1. **Prep the sandbox** (once per environment):
   ```bash
   chmod +x setup-sandbox.sh
   ./setup-sandbox.sh
   ```
   This starts a local Docker registry on `:5000`, installs Trivy, pulls the
   ZAP image, and confirms `kubectl` connectivity.

2. **Push code to Gitea**:
   ```bash
   git init
   git remote add origin http://gitea:3000/youruser/securebank-app.git
   git add .
   git commit -m "Initial commit"
   git push -u origin main
   ```

3. **Configure Jenkins**:
   - Add credentials with ID `gitea-credentials` (Gitea username + token/password) in *Manage Jenkins → Credentials*.
   - Create a new **Pipeline** job, point it at this Gitea repo, and set the script path to `Jenkinsfile`.

4. **Run the build.** Each stage gates the next:
   - Unit tests fail → pipeline stops.
   - SpotBugs finds a medium+ severity issue → pipeline stops.
   - Dependency-Check finds a CVE with CVSS ≥ 7 → pipeline stops.
   - Trivy finds a HIGH/CRITICAL CVE in the built image → pipeline stops, image never reaches the registry.
   - Only a clean image gets deployed to Kubernetes.
   - ZAP baseline scan runs against the live deployment and is archived as a report for review.

5. **Verify deployment**:
   ```bash
   kubectl get pods -l app=securebank
   kubectl port-forward svc/securebank-service 8080:8080
   curl http://localhost:8080/health
   ```

## Notes / things to adjust for your environment

- Update `GITEA_REPO` in the `Jenkinsfile` to match your actual Gitea org/user.
- The local registry runs unauthenticated on `:5000` for simplicity — fine for a sandbox, not for production.
- Dependency-Check requires an initial NVD database download on first run; this can take a few minutes the very first time the pipeline executes.
- ZAP baseline scan is non-blocking (`|| true`) by default so it doesn't fail the build on warnings; flip that off once you've tuned the rules to your app to make it a hard gate too.
