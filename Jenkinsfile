// Pipeline CI/CD - StationSki (microservices)
pipeline {
    agent any

    parameters {
        booleanParam(name: 'RUN_SONAR', defaultValue: false, description: 'Analyse SonarQube (serveur "sonarqube" configuré dans Jenkins)')
        booleanParam(name: 'DEPLOY', defaultValue: true, description: 'Démarrer la stack avec docker compose')
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build & tests unitaires') {
            steps {
                dir('backend') {
                    sh 'chmod +x mvnw && ./mvnw -B -ntp clean verify'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/**/target/surefire-reports/*.xml'
                    archiveArtifacts allowEmptyArchive: true, artifacts: 'backend/*/target/*.jar', fingerprint: true
                }
            }
        }

        stage('SonarQube') {
            when { expression { params.RUN_SONAR } }
            steps {
                dir('backend') {
                    withSonarQubeEnv('sonarqube') {
                        sh './mvnw -B -ntp sonar:sonar -Dsonar.projectKey=gl5-g2-stationski'
                    }
                }
            }
        }

        stage('Images Docker') {
            steps {
                sh 'docker compose build'
            }
        }

        stage('Déploiement (docker compose)') {
            when { expression { params.DEPLOY } }
            steps {
                sh 'docker compose up -d'
                sh 'docker compose ps'
            }
        }
    }
}
