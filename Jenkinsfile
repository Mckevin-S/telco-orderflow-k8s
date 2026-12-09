// Pipeline nocturne de non-régression : rejoue les mêmes scénarios sur le legacy et sur le nouveau service,
// puis lance les tests de charge k6. Agents Kubernetes (plugin Jenkins Kubernetes).
pipeline {
  agent {
    kubernetes {
      yaml '''
        apiVersion: v1
        kind: Pod
        spec:
          containers:
            - name: maven
              image: maven:3.9-eclipse-temurin-21
              command: [sleep, infinity]
            - name: node
              image: node:22-alpine
              command: [sleep, infinity]
            - name: k6
              image: grafana/k6:0.54.0
              command: [sleep, infinity]
      '''
    }
  }

  triggers { cron('H 3 * * *') }

  options {
    timeout(time: 45, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '30'))
  }

  parameters {
    string(name: 'TARGET_ENV', defaultValue: 'staging', description: 'Environnement cible (staging, prod-canary)')
  }

  stages {
    stage('Tests unitaires et intégration') {
      parallel {
        stage('order-service') { steps { container('maven') { dir('services/order-service') { sh 'mvn -B verify' } } } }
        stage('legacy-oms') { steps { container('node') { dir('legacy/middleware') { sh 'npm test' } } } }
      }
    }

    stage('Non-régression legacy ↔ nouveau service') {
      steps {
        container('node') {
          sh 'node tests/non-regression/compare-eligibility.mjs --env ${TARGET_ENV}'
        }
      }
    }

    stage('Charge k6') {
      steps {
        container('k6') {
          sh 'k6 run --env BASE_URL=https://${TARGET_ENV}.orderflow.local tests/load/prise-de-commande.js --summary-export=k6-summary.json'
        }
      }
    }
  }

  post {
    always {
      junit allowEmptyResults: true, testResults: 'services/*/target/*-reports/TEST-*.xml'
      archiveArtifacts allowEmptyArchive: true, artifacts: 'k6-summary.json, tests/non-regression/report.json'
    }
    failure {
      echo 'Non-régression en échec : bascule de route bloquée (voir docs/migration/dossier-de-migration.md).'
    }
  }
}
