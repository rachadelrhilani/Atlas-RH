pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    stages {
        stage('Build and test') {
            steps {
                sh 'mvn -B -ntp clean verify'
            }
        }

        stage('Archive JaCoCo report') {
            steps {
                archiveArtifacts artifacts: 'target/site/jacoco/**', fingerprint: true
            }
        }

        stage('SonarQube analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh 'mvn -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:3.10.0.2594:sonar -Dsonar.host.url="$SONAR_HOST_URL"'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Build Docker image') {
            steps {
                sh 'docker build --tag "hr-management:$GIT_COMMIT" .'
            }
        }

        stage('Push Docker Hub image') {
            when {
                branch 'main'
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKERHUB_USERNAME',
                    passwordVariable: 'DOCKERHUB_TOKEN'
                )]) {
                    sh '''
                        set +x
                        export DOCKER_CONFIG="$(mktemp -d)"
                        cleanup() {
                            docker logout >/dev/null 2>&1 || true
                            rm -rf "$DOCKER_CONFIG"
                        }
                        trap cleanup EXIT
                        printf '%s' "$DOCKERHUB_TOKEN" | docker login --username "$DOCKERHUB_USERNAME" --password-stdin
                        docker tag "hr-management:$GIT_COMMIT" "$DOCKERHUB_USERNAME/hr-management:latest"
                        docker tag "hr-management:$GIT_COMMIT" "$DOCKERHUB_USERNAME/hr-management:$GIT_COMMIT"
                        docker push "$DOCKERHUB_USERNAME/hr-management:latest"
                        docker push "$DOCKERHUB_USERNAME/hr-management:$GIT_COMMIT"
                    '''
                }
            }
        }
    }
}
