pipeline {
    agent any

    parameters {
        string(
            name: 'ARTIFACT_VERSION',
            defaultValue: '1.0.0-1',
            description: 'Build version stored in Nexus, for example 1.0.0-1'
        )
    }

    environment {
        NEXUS_URL = 'http://nexus:8081'
        NEXUS_CREDENTIALS_ID = 'nexus_cred'
        APP_ARTIFACT_VERSION = "${params.ARTIFACT_VERSION}"
        ANSIBLE_HOST_KEY_CHECKING = 'False'
    }

    options {
        skipDefaultCheckout true
        disableConcurrentBuilds()
    }

    stages {
        stage('Git clone ansible') {
            steps {
                checkout scm
            }
        }

        stage('Download from Nexus') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: env.NEXUS_CREDENTIALS_ID,
                    usernameVariable: 'NEXUS_USER',
                    passwordVariable: 'NEXUS_PASSWORD'
                )]) {
                    sh '''
                        mkdir -p lab5/deploy/artifacts
                        curl --fail --silent --show-error \
                            --user "${NEXUS_USER}:${NEXUS_PASSWORD}" \
                            "${NEXUS_URL}/repository/lab5-artifacts/allure/${APP_ARTIFACT_VERSION}/allure.jar" \
                            --output lab5/deploy/artifacts/allure.jar
                    '''
                }
            }
        }

        stage('Run ansible') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'app_host_ssh',
                    usernameVariable: 'APP_USER',
                    passwordVariable: 'APP_PASSWORD'
                )]) {
                    sh '''
                        ansible-playbook \
                            -i lab5/deploy/ansible/inventory.ini \
                            lab5/deploy/ansible/deploy.yml \
                            -e "ansible_user=${APP_USER}" \
                            -e "ansible_password=${APP_PASSWORD}"
                    '''
                }
            }
        }
    }
}
