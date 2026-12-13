pipeline {
    agent any

    tools {
        jdk 'jdk17'
        maven 'maven3'
    }

    environment {
        NEXUS_URL = 'http://nexus:8081'
        NEXUS_CREDENTIALS_ID = 'nexus_cred'
        ARTIFACT_VERSION = "1.0.0-${BUILD_NUMBER}"
    }

    options {
        skipDefaultCheckout true
        disableConcurrentBuilds()
    }

    stages {
        stage('Environment Check') {
            steps {
                sh '''
                    echo "Java version:"
                    java -version
                    echo "Maven version:"
                    mvn -version
                    echo "Current directory:"
                    pwd
                    echo "JAVA_HOME: ${JAVA_HOME}"
                '''
            }
        }

        stage('Git clone') {
            steps {
                checkout scm
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'mvn -f lab5/app/pom.xml sonar:sonar -DskipTests'
                }
            }
        }

        stage('Run test') {
            steps {
                sh 'mvn -f lab5/app/pom.xml clean test'
            }
        }

        stage('Generate Allure report') {
            steps {
                allure includeProperties: false,
                    jdk: '',
                    reportBuildPolicy: 'ALWAYS',
                    results: [[path: 'lab5/app/target/allure-results']]
            }
        }

        stage('Deploy to Nexus') {
            steps {
                sh 'mvn -f lab5/app/pom.xml -DskipTests package'
                withCredentials([usernamePassword(
                    credentialsId: env.NEXUS_CREDENTIALS_ID,
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASSWORD'
                )]) {
                    sh '''
                        curl --fail --silent --show-error \
                            --user "${NEXUS_USER}:${NEXUS_PASSWORD}" \
                            --upload-file lab5/app/target/allure-1.0.0.jar \
                            "${NEXUS_URL}/repository/lab5-artifacts/allure/${ARTIFACT_VERSION}/allure.jar"
                    '''
                }
            }
        }

        stage('Run Job') {
            steps {
                build job: 'lab5-deploy',
                    wait: false,
                    parameters: [string(
                        name: 'ARTIFACT_VERSION',
                        value: env.ARTIFACT_VERSION
                    )]
            }
        }
    }

    post {
        always {
            junit testResults: 'lab5/app/target/surefire-reports/*.xml', allowEmptyResults: true
        }
        success {
            archiveArtifacts artifacts: 'lab5/app/target/allure-1.0.0.jar', fingerprint: true
        }
    }
}
