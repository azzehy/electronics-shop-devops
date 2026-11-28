// Delivery pipeline for the Electronics Shop (runs on Jenkins, branch main).
//
//   Detect changes -> Test (+ coverage) -> SonarQube quality gate -> Build images -> Trivy scan -> Push to GHCR
//
// GitHub Actions already checks every pull request; this pipeline turns what is merged into
// analysed, scanned and published Docker images.

pipeline {
    agent any

    options {
        timestamps()
        timeout(time: 90, unit: 'MINUTES')
        disableConcurrentBuilds()                       // one build at a time
        buildDiscarder(logRotator(numToKeepStr: '15'))  // keep the last 15 builds
    }

    // Jenkins runs on a laptop, so GitHub cannot call it (no webhook): check GitHub every 5 minutes instead
    triggers {
        pollSCM('H/5 * * * *')
    }

    // "Build with Parameters" in Jenkins. Automatic (polled) builds use the default value: false.
    parameters {
        booleanParam(name: 'BUILD_ALL', defaultValue: false,
                     description: 'Rebuild, scan and push ALL services, even unchanged ones (e.g. to pick up base image security patches)')
    }

    environment {
        SONAR_PLUGIN = 'org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382'
        JACOCO       = 'org.jacoco:jacoco-maven-plugin:0.8.16'
        TRIVY_IMAGE  = 'aquasec/trivy:0.76.2'
    }

    stages {

        stage('Detect changes') {
            steps {
                script {
                    env.TAG = sh(script: 'git rev-parse --short=7 HEAD', returnStdout: true).trim()

                    // Compare with the last successful build; everything is rebuilt when BUILD_ALL is ticked,
                    // on the first build, or when the pipeline itself changed
                    def base = env.GIT_PREVIOUS_SUCCESSFUL_COMMIT
                    def changed = base ? sh(script: "git diff --name-only ${base} HEAD", returnStdout: true).trim() : ''
                    boolean everything = params.BUILD_ALL || !base || changed.contains('Jenkinsfile') || changed.contains('jenkins/')

                    def backend = []
                    for (svc in backendServices()) {
                        if (everything || changed.contains("${svc}/")) { backend << svc }
                    }
                    env.BACKEND = backend.join(',')
                    env.FRONTEND = (everything || changed.contains('electronics-shop-frontend/')) ? 'true' : 'false'

                    // SonarQube runs only once its token has been configured (jenkins/sonar-setup.sh)
                    withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_CHECK')]) {
                        env.SONAR_ENABLED = (SONAR_CHECK != 'not-set') ? 'true' : 'false'
                    }

                    echo "Commit ${env.TAG} | backend: [${env.BACKEND}] | frontend: ${env.FRONTEND} | sonar: ${env.SONAR_ENABLED} | push: ${env.PUSH_IMAGES}"
                }
            }
        }

        stage('Test') {
            when { expression { env.BACKEND } }
            steps {
                script {
                    // Bounded parallelism: 2 lanes run side by side, each lane tests its services one after the other.
                    // (8 Maven builds + their Testcontainers databases at once would need too much RAM.)
                    def services = env.BACKEND.split(',')
                    def lanes = [[], []]
                    for (int i = 0; i < services.size(); i++) { lanes[i % 2] << services[i] }

                    def branches = [:]
                    for (int l = 0; l < lanes.size(); l++) {
                        def lane = lanes[l]
                        if (lane) {
                            branches["lane ${l + 1}"] = {
                                for (svc in lane) {
                                    dir(svc) {
                                        // prepare-agent records coverage while tests run, report writes jacoco.xml for SonarQube
                                        sh "./mvnw -B -ntp ${JACOCO}:prepare-agent verify ${JACOCO}:report"
                                    }
                                }
                            }
                        }
                    }
                    parallel branches
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: '*/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube') {
            when { expression { env.BACKEND && env.SONAR_ENABLED == 'true' } }
            steps {
                script {
                    for (svc in env.BACKEND.split(',')) {
                        dir(svc) {
                            withSonarQubeEnv('sonarqube') {
                                sh """./mvnw -B -ntp ${SONAR_PLUGIN}:sonar \
                                      -Dsonar.projectKey=electronics-shop-${imageName(svc)} \
                                      -Dsonar.projectName='Electronics Shop - ${svc}' \
                                      -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml"""
                            }
                            // SonarQube calls Jenkins back (webhook) when the analysis is processed
                            timeout(time: 10, unit: 'MINUTES') {
                                waitForQualityGate abortPipeline: true
                            }
                        }
                    }
                }
            }
        }

        stage('Build images') {
            when { expression { env.BACKEND || env.FRONTEND == 'true' } }
            steps {
                script {
                    for (folder in imagesToBuild()) {
                        def image = "${env.REGISTRY}/electronics-shop-${imageName(folder)}"
                        sh "docker build -t ${image}:${env.TAG} -t ${image}:latest ${folder}"
                    }
                }
            }
        }

        stage('Trivy scan') {
            when { expression { env.BACKEND || env.FRONTEND == 'true' } }
            steps {
                script {
                    // Scan every image, then fail the stage if any had a fixable CRITICAL vulnerability.
                    // Accepted risks are listed in .trivyignore.yaml (with a reason and an expiry date).
                    // The Docker daemon cannot see Jenkins' workspace, so the ignore file is piped into the container.
                    for (folder in imagesToBuild()) {
                        def image = "${env.REGISTRY}/electronics-shop-${imageName(folder)}:${env.TAG}"
                        catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                            sh """cat .trivyignore.yaml | docker run --rm -i \
                                  -v /var/run/docker.sock:/var/run/docker.sock \
                                  -v trivy-cache:/root/.cache \
                                  --entrypoint sh ${TRIVY_IMAGE} -c 'cat > /tmp/trivyignore.yaml && \
                                  trivy image --scanners vuln --severity CRITICAL --ignore-unfixed \
                                  --ignorefile /tmp/trivyignore.yaml \
                                  --timeout 15m --exit-code 1 --no-progress ${image}'"""
                        }
                    }
                }
            }
        }

        stage('Push to GHCR') {
            when {
                allOf {
                    expression { env.PUSH_IMAGES == 'true' }
                    expression { currentBuild.currentResult == 'SUCCESS' }   // never publish an image that failed a check
                    expression { env.BACKEND || env.FRONTEND == 'true' }
                }
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'ghcr', usernameVariable: 'GHCR_USER', passwordVariable: 'GHCR_TOKEN')]) {
                    // Single quotes: the shell reads the secret, Groovy never puts it in the command line or the log
                    sh 'echo "$GHCR_TOKEN" | docker login ghcr.io -u "$GHCR_USER" --password-stdin'
                }
                script {
                    for (folder in imagesToBuild()) {
                        def image = "${env.REGISTRY}/electronics-shop-${imageName(folder)}"
                        sh "docker push ${image}:${env.TAG} && docker push ${image}:latest"
                    }
                }
            }
            post {
                always { sh 'docker logout ghcr.io || true' }
            }
        }
    }

    post {
        always {
            script {
                // Keep the ":latest" images, remove this build's SHA tags and dangling layers to save disk space
                for (folder in imagesToBuild()) {
                    sh "docker rmi ${env.REGISTRY}/electronics-shop-${imageName(folder)}:${env.TAG} > /dev/null 2>&1 || true"
                }
                sh 'docker image prune -f > /dev/null || true'
            }
        }
        success {
            echo "Delivered commit ${env.TAG}"
        }
    }
}

// ---------- helpers ----------

def backendServices() {
    return ['Auth', 'Catalogue', 'Client', 'Commande', 'Eureka-Server', 'GateWay', 'Notification', 'Produit']
}

/** Folder name -> image name (same names as docker-compose.yml) */
def imageName(String folder) {
    def names = [
        'Auth': 'auth', 'Catalogue': 'catalogue', 'Client': 'client', 'Commande': 'commande',
        'Eureka-Server': 'eureka', 'GateWay': 'gateway', 'Notification': 'notification',
        'Produit': 'produit', 'electronics-shop-frontend': 'frontend'
    ]
    return names[folder]
}

/** Folders whose Docker image must be (re)built in this run */
def imagesToBuild() {
    def folders = env.BACKEND ? env.BACKEND.split(',').toList() : []
    if (env.FRONTEND == 'true') { folders << 'electronics-shop-frontend' }
    return folders
}
