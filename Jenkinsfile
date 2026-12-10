pipeline {
    agent any

    // Poll GitHub every ~2 minutes and build when there are new commits
    triggers {
        pollSCM('H/2 * * * *')
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew clean compileJava --no-daemon'
            }
        }

        stage('Test') {
            steps {
                sh './gradlew test --no-daemon'
            }
            post {
                always {
                    junit 'build/test-results/test/*.xml'
                }
            }
        }

        stage('Coverage') {
            steps {
                // Fails the build if coverage < 75%
                sh './gradlew jacocoTestCoverageVerification --no-daemon'
            }
        }

        stage('Package') {
            steps {
                sh './gradlew jar --no-daemon'
                archiveArtifacts artifacts: 'build/libs/*.jar', fingerprint: true
            }
        }
    }
    post {
        success { echo 'Build, tests and coverage all passed.' }
        failure { echo 'Build failed - check the stage logs above.' }
    }
}
