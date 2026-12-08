pipeline {
    agent any

    environment {
        MAVEN_HOME = "${HOME}/workspace/.tools/apache-maven-3.9.9"
        TRUSTSTORE = "${HOME}/workspace/.tools/certs/egress-truststore.jks"
        MAVEN_OPTS = "-Djava.net.preferIPv4Stack=true -Djavax.net.ssl.trustStore=${TRUSTSTORE} -Djavax.net.ssl.trustStorePassword=changeit"
    }

    stages {
        stage('Checkout') {
            steps {
                sh 'git -C "$WORKSPACE" pull --ff-only || git clone https://github.com/Praveens0310/java-testng-selenium-suite.git "$WORKSPACE"'
            }
        }
        stage('Test') {
            steps {
                sh './run-tests.sh'
            }
        }
    }

    post {
        always {
            junit 'target/surefire-reports/*.xml'
            archiveArtifacts artifacts: 'target/surefire-reports/*.txt, target/cucumber-report.html', allowEmptyArchive: true
        }
    }
}
