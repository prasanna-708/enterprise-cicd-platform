pipeline {
    agent any

    environment {
        IMAGE_NAME = 'ghcr.io/prasanna-708/employee-management'
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Checking out source code'
                checkout scm
            }
        }

        stage('Check GitOps Commit') {
            steps {
                script {
                    def message = sh(
                        script: 'git log -1 --pretty=%s',
                        returnStdout: true
                    ).trim()

                    if (message.startsWith('[skip ci]')) {
                        env.SKIP_CI = 'true'
                        echo 'GitOps-only commit detected. Skipping CI/CD stages.'
                    }
                }
            }
        }

        stage('Build') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                sh 'mvn clean compile'
            }
        }

        stage('Test') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                sh 'mvn test'
            }
        }

        stage('Package') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                sh 'mvn clean package -DskipTests'
            }
        }

        stage('Docker Build') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                sh 'docker build -t ${IMAGE_NAME}:${BUILD_NUMBER} .'
            }
        }

        stage('Trivy Security Scan') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                sh 'trivy image --severity HIGH,CRITICAL --exit-code 1 ${IMAGE_NAME}:${BUILD_NUMBER}'
            }
        }

        stage('Push Image to GHCR') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'github-ghcr-creds',
                        usernameVariable: 'GHCR_USER',
                        passwordVariable: 'GHCR_TOKEN'
                    )
                ]) {
                    sh '''
                        set +x
                        echo "$GHCR_TOKEN" | docker login ghcr.io \
                            -u "$GHCR_USER" --password-stdin

                        docker push "${IMAGE_NAME}:${BUILD_NUMBER}"
                        docker logout ghcr.io
                    '''
                }
            }
        }

        stage('Update GitOps Helm Values') {
            when {
                expression { env.SKIP_CI != 'true' }
            }
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'github-repo-creds',
                        usernameVariable: 'GIT_USERNAME',
                        passwordVariable: 'GIT_TOKEN'
                    )
                ]) {
                    sh '''
                        set +x

                        sed -i "s|^  repository:.*|  repository: ${IMAGE_NAME}|" employee-management/values.yaml
                        sed -i "s|^  tag:.*|  tag: \\"${BUILD_NUMBER}\\"|" employee-management/values.yaml

                        git config user.name "Jenkins"
                        git config user.email "jenkins@localhost"

                        git add employee-management/values.yaml

                        if git diff --cached --quiet; then
                            echo "No Helm changes to commit."
                            exit 0
                        fi

                        git commit -m "[skip ci] Update employee image to build ${BUILD_NUMBER}"

                        cat > "$WORKSPACE/.git-askpass" <<'ASKPASS'
#!/bin/sh
case "$1" in
    *Username*) printf '%s\n' "$GIT_USERNAME" ;;
    *Password*) printf '%s\n' "$GIT_TOKEN" ;;
    *) exit 1 ;;
esac
ASKPASS

                        chmod 700 "$WORKSPACE/.git-askpass"
                        trap 'rm -f "$WORKSPACE/.git-askpass"' EXIT

                        export GIT_ASKPASS="$WORKSPACE/.git-askpass"
                        export GIT_TERMINAL_PROMPT=0

                        git push origin HEAD:main
                    '''
                }
            }
        }
    }

    post {
        success {
            echo 'CI/CD pipeline completed successfully!'
        }
        failure {
            echo 'CI/CD pipeline failed. Check the console output.'
        }
    }
}
