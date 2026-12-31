// Runs for every pull request: test, build, scan, then deploy its sandbox.
pipeline {
    agent none

    options {
        // Runs wait for each other: stopping one in the middle of a Helm update would leave
        // the release locked.
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        IMAGE = 'registry.registry.svc.cluster.local/clinic-booking'
    }

    stages {
        stage('Build') {
            agent {
                kubernetes { yamlFile 'ci/build-pod.yaml' }
            }
            stages {
                stage('Test') {
                    steps {
                        script { env.TAG = env.GIT_COMMIT.take(7) }
                        container('maven') {
                            sh 'mvn -B -ntp -f demo-app/pom.xml verify'
                        }
                    }
                    post {
                        always { junit 'demo-app/target/surefire-reports/*.xml' }
                    }
                }
                stage('Build image') {
                    steps {
                        container('buildkit') {
                            sh '''
                                buildctl-daemonless.sh build \
                                  --frontend dockerfile.v0 \
                                  --local context=demo-app \
                                  --local dockerfile=demo-app \
                                  --opt build-arg:GIT_COMMIT="$TAG" \
                                  --output "type=image,name=$IMAGE:$TAG,push=true,registry.insecure=true" \
                                  --export-cache "type=registry,ref=$IMAGE:cache,mode=max,registry.insecure=true" \
                                  --import-cache "type=registry,ref=$IMAGE:cache,registry.insecure=true"
                            '''
                        }
                    }
                }
                stage('Scan image') {
                    steps {
                        container('trivy') {
                            // Report serious problems, but block only on critical ones that have a fix.
                            sh '''
                                trivy image --insecure --quiet --scanners vuln --ignore-unfixed \
                                  --severity HIGH,CRITICAL "$IMAGE:$TAG"
                                trivy image --insecure --quiet --scanners vuln --ignore-unfixed \
                                  --severity CRITICAL --exit-code 1 "$IMAGE:$TAG" > /dev/null
                            '''
                        }
                    }
                }
            }
        }

        stage('Deploy sandbox') {
            when { changeRequest() }
            agent {
                kubernetes {
                    yamlFile 'ci/deploy-pod.yaml'
                    defaultContainer 'tools'
                }
            }
            steps {
                sh 'sh ci/deploy-sandbox.sh'
                script {
                    if (env.GITHUB_TOKEN_ENABLED == 'true') {
                        withCredentials([usernamePassword(credentialsId: 'github-token',
                                usernameVariable: 'GITHUB_USER', passwordVariable: 'GITHUB_TOKEN')]) {
                            sh 'sh ci/comment-pr.sh'
                        }
                    }
                }
            }
        }
    }
}
