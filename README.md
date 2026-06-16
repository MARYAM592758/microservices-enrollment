## Etapes de lancement de projet

Chaque service doit etre lance dans un terminal separe, en respectant l'ordre suivant.

## 1
cd C:\microservices-enrollment\service-discovery
mvn spring-boot:run
## 2
cd C:\microservices-enrollment\student-service
mvn spring-boot:run
## 3
cd C:\microservices-enrollment\course-service
mvn spring-boot:run
## 4
cd C:\microservices-enrollment\enrollment-service
mvn spring-boot:run
## 5
cd C:\microservices-enrollment\api-gateway
mvn spring-boot:run
## 6
cd C:\microservices-enrollment\frontend
mvn spring-boot:run


## Remarque

Il est recommande d'attendre que chaque service soit bien demarre avant de lancer le service suivant.
