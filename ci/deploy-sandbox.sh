#!/bin/sh
# Creates or updates the sandbox of one pull request.
# Needs: CHANGE_ID (pull request number), IMAGE, TAG
set -eu

release="pr-$CHANGE_ID"
namespace="sandbox-$release"

kubectl apply -f - <<EOF
apiVersion: v1
kind: Namespace
metadata:
  name: $namespace
  labels:
    pod-security.kubernetes.io/enforce: restricted
    kube-sandbox/pull-request: "$CHANGE_ID"
---
apiVersion: rbac.authorization.k8s.io/v1
kind: RoleBinding
metadata:
  name: sandbox-deployer
  namespace: $namespace
roleRef:
  apiGroup: rbac.authorization.k8s.io
  kind: ClusterRole
  name: sandbox-editor
subjects:
  - kind: ServiceAccount
    name: sandbox-deployer
    namespace: jenkins-agents
EOF

# A new permission takes a moment to reach the API server.
tries=0
until kubectl -n "$namespace" get secrets >/dev/null 2>&1; do
  tries=$((tries + 1))
  [ "$tries" -lt 30 ] || { echo "No access to $namespace after 30 s"; exit 1; }
  sleep 1
done

if ! helm upgrade --install "$release" charts/sandbox --namespace "$namespace" \
  --set "app.image.repository=$IMAGE" --set-string "app.image.tag=$TAG" --wait --timeout 5m; then
  echo "The sandbox did not become ready. Its state:"
  kubectl -n "$namespace" get pods,events --sort-by=.metadata.creationTimestamp || true
  kubectl -n "$namespace" logs deploy/web --tail=60 || true
  exit 1
fi

# The previous version can still answer for a few seconds after an update. Succeed only when a
# visitor coming through the ingress controller gets this commit.
tries=0
until curl -sf -H "Host: $release.sandbox.localhost" http://traefik.traefik.svc.cluster.local/ | grep -q "$TAG"; do
  tries=$((tries + 1))
  [ "$tries" -lt 30 ] || { echo "$release does not serve $TAG"; exit 1; }
  sleep 2
done
echo "Ready: http://$release.sandbox.localhost"
