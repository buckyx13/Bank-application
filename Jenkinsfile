pipeline {
    agent any

    environment {
        IMAGE_NAME    = "securebank"
        IMAGE_TAG     = "${BUILD_NUMBER}"
        REGISTRY      = "localhost:5000"
        GITEA_REPO    = "http://gitea:3000/youruser/securebank-app.git"
        GITEA_CRED_ID = "gitea-credentials"
        K8S_NAMESPACE = "default"
    }

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'main',
                    url: "${GITEA_REPO}",
                    credentialsId: "${GITEA_CRED_ID}"
            }
        }

        stage('Build & Unit Test') {
            steps {
                sh 'mvn -B clean test'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('SAST - SpotBugs') {
            steps {
                sh 'mvn -B spotbugs:check'
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/spotbugsXml.xml', allowEmptyArchive: true
                }
            }
        }

        stage('SCA - Dependency-Check') {
            steps {
                sh 'mvn -B org.owasp:dependency-check-maven:check'
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/dependency-check-report.html', allowEmptyArchive: true
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package -DskipTests'
            }
        }

        stage('Docker Build') {
            steps {
                sh "docker build -t ${IMAGE_NAME}:${IMAGE_TAG} ."
            }
        }

        stage('Container Scan - Trivy') {
            steps {
                // Fails the build on HIGH/CRITICAL CVEs in the image
                sh "trivy image --exit-code 1 --severity HIGH,CRITICAL --no-progress ${IMAGE_NAME}:${IMAGE_TAG}"
            }
        }

        stage('Push to Local Registry') {
            steps {
                sh """
                    docker tag ${IMAGE_NAME}:${IMAGE_TAG} ${REGISTRY}/${IMAGE_NAME}:${IMAGE_TAG}
                    docker tag ${IMAGE_NAME}:${IMAGE_TAG} ${REGISTRY}/${IMAGE_NAME}:latest
                    docker push ${REGISTRY}/${IMAGE_NAME}:${IMAGE_TAG}
                    docker push ${REGISTRY}/${IMAGE_NAME}:latest
                """
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                sh """
                    kubectl apply -n ${K8S_NAMESPACE} -f k8s/deployment.yaml
                    kubectl apply -n ${K8S_NAMESPACE} -f k8s/service.yaml
                    kubectl apply -n ${K8S_NAMESPACE} -f k8s/networkpolicy.yaml
                    kubectl set image deployment/securebank-deployment securebank=${REGISTRY}/${IMAGE_NAME}:${IMAGE_TAG} -n ${K8S_NAMESPACE}
                    kubectl rollout status deployment/securebank-deployment -n ${K8S_NAMESPACE} --timeout=120s
                """
            }
        }

        stage('DAST - OWASP ZAP Baseline') {
            steps {
                sh """
                    docker run --rm -t --network host \
                      owasp/zap2docker-stable zap-baseline.py \
                      -t http://securebank-service:8080 \
                      -r zap-report.html || true
                """
            }
            post {
                always {
                    archiveArtifacts artifacts: 'zap-report.html', allowEmptyArchive: true
                }
            }
        }
    }

    post {
        success {
            echo "Pipeline completed successfully. Image ${IMAGE_NAME}:${IMAGE_TAG} deployed."
        }
        failure {
            echo "Pipeline FAILED — a security or quality gate blocked this build. Check stage logs."
        }
        always {
            sh "docker rmi ${IMAGE_NAME}:${IMAGE_TAG} || true"
        }
    }
}
