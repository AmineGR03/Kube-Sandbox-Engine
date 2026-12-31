// Deletes the sandbox of every closed pull request. It lives here, not in the repository's
// pipeline, so a pull request cannot change what gets deleted.
pipeline {
    agent {
        kubernetes {
            defaultContainer 'tools'
            yaml '''
                apiVersion: v1
                kind: Pod
                spec:
                  serviceAccountName: sandbox-deployer
                  containers:
                    - name: tools
                      image: alpine/k8s:1.37.4
                      command: [sleep, infinity]
                      resources:
                        requests: {cpu: 50m, memory: 64Mi}
                        limits: {memory: 256Mi}
            '''
        }
    }
    options {
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 10, unit: 'MINUTES')
    }
    stages {
        stage('Clean up') {
            steps {
                script {
                    def cleanup = '''
                        set -eu
                        if [ -n "${GITHUB_TOKEN:-}" ]; then
                          set -- -H "Authorization: Bearer $GITHUB_TOKEN"
                        fi
                        kubectl get namespaces -l kube-sandbox/pull-request \
                          -o jsonpath='{range .items[*]}{.metadata.name} {.metadata.labels.kube-sandbox/pull-request}{"\\n"}{end}' |
                        while read -r namespace number; do
                          # Delete only on a clear "closed". No answer from GitHub means keep.
                          state=$(curl -sf "$@" "https://api.github.com/repos/$GITHUB_REPOSITORY/pulls/$number" | jq -r .state) || state=unknown
                          echo "$namespace: pull request $number is $state"
                          if [ "$state" = closed ]; then
                            kubectl delete namespace "$namespace" --wait=false
                          fi
                        done
                    '''
                    if (env.GITHUB_TOKEN_ENABLED == 'true') {
                        withCredentials([usernamePassword(credentialsId: 'github-token',
                                usernameVariable: 'GITHUB_USER', passwordVariable: 'GITHUB_TOKEN')]) {
                            sh cleanup
                        }
                    } else {
                        sh cleanup
                    }
                }
            }
        }
    }
}
