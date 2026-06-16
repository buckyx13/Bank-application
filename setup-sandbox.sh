#!/bin/bash
# One-time setup for the CICD Sandbox Environment.
# Run this on the Jenkins agent host before first pipeline execution.
set -e

echo "==> Starting local Docker registry on port 5000 (if not already running)..."
docker inspect registry >/dev/null 2>&1 || \
  docker run -d -p 5000:5000 --restart=always --name registry registry:2

echo "==> Installing Trivy (container image scanner)..."
if ! command -v trivy >/dev/null 2>&1; then
  sudo apt-get update -y
  sudo apt-get install -y wget apt-transport-https gnupg lsb-release
  wget -qO - https://aquasecurity.github.io/trivy-repo/deb/public.key | sudo apt-key add -
  echo "deb https://aquasecurity.github.io/trivy-repo/deb $(lsb_release -sc) main" | \
    sudo tee -a /etc/apt/sources.list.d/trivy.list
  sudo apt-get update -y
  sudo apt-get install -y trivy
else
  echo "Trivy already installed."
fi

echo "==> Pulling OWASP ZAP baseline scan image..."
docker pull owasp/zap2docker-stable

echo "==> Verifying kubectl access to single-node cluster..."
kubectl cluster-info

echo "==> Setup complete."
echo "Next steps:"
echo "  1. In Jenkins: add credentials 'gitea-credentials' (Gitea username/password or token)."
echo "  2. Push this project to your Gitea repo."
echo "  3. Create a Jenkins Pipeline job pointing to the Jenkinsfile in this repo."
