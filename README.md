# Projet fusionné : ateliers 6 + 8 (Keycloak) + 9 (Docker Compose)

Démarrage : `docker compose up --build`

- La Gateway (8085) et Candidat (8081) exigent un token Keycloak. La création d'un candidat exige le rôle `admin`.
- Utilisateurs : `amine` / `password` (user), `ahmed` / `password` (admin).
- Client : `candidat-service`, secret `secret-demo`. Console Keycloak : `admin` / `admin`.
- Identifiants de démonstration : à ne pas utiliser en production.
- Lancement sans Docker : `docker compose up keycloak rabbitmq`, puis les services un par un comme ci-dessous.

---

# Atelier Eureka & API Gateway — Applications Web Distribuées

Architecture microservices polyglotte (Java, Node.js, Python) : un serveur de découverte **Eureka** et une **API Gateway** (Spring Cloud Gateway) comme point d'entrée unique.

## Équipe

- Mouhamed Salem
- AbdelMalek Louati
- Ayette Boubaya
- Mariem Bouglia
- Souhail Sboui
- Nayssen Kssissa

## Architecture

```
                    ┌──────────────────────────┐
   Client ────────► │  API Gateway  :8085      │
 (Postman, Swagger) │  (Spring Cloud Gateway)  │
                    └────────────┬─────────────┘
                                 │ lb://<nom Eureka>
                    ┌────────────▼─────────────┐
                    │  Eureka Server  :8761    │ ◄── enregistrement + heartbeat
                    └────────────┬─────────────┘
          ┌───────────┬──────────┴┬──────────────┐
          ▼           ▼           ▼              ▼
     Candidat :8081  Job :8082  Meeting :8083  Notification :8084
     Spring + H2     Spring     Node/Express   Python/FastAPI
```

| Microservice | Technologie | Port | Nom dans Eureka |
|---|---|---|---|
| Eureka Server | Spring Boot | 8761 | – |
| Candidat | Spring Boot + H2 | 8081 | CANDIDAT |
| Job | Spring Boot | 8082 | JOB |
| Meeting | Node.js / Express | 8083 | MEETING |
| Notification | Python / FastAPI | 8084 | NOTIFICATION |
| Candidature | Spring Boot + H2 + OpenFeign | 8086 | CANDIDATURE |
| **API Gateway** | Spring Cloud Gateway | 8085 | GATEWAY |

## Prérequis

- JDK 17+ (le wrapper Maven `mvnw` est fourni dans chaque module)
- Node.js 18+ et npm
- Python 3.10+ et pip
- (optionnel) Postman

## Lancement

Respecter l'ordre : **Eureka d'abord**, puis les microservices, puis la Gateway.

| # | Service | Commandes |
|---|---|---|
| 1 | Eureka | `cd eureka/eureka` → `mvnw.cmd spring-boot:run` |
| 2 | Candidat | `cd condidat/condidat` → `mvnw.cmd spring-boot:run` |
| 3 | Job | `cd job/job` → `mvnw.cmd spring-boot:run` |
| 3b | Candidature | `cd candidature/candidature` → `mvnw.cmd spring-boot:run` |
| 4 | Meeting | `cd meeting` → `npm install` → `node index.js` |
| 5 | Notification | `cd notification` → `pip install -r requirements.txt` → `$env:PORT=8084; uvicorn main:app --port 8084` |
| 6 | Gateway | `cd gateway/gateway` → `mvnw.cmd spring-boot:run` |

Sous Linux/macOS, remplacer `mvnw.cmd` par `./mvnw` et `$env:PORT=8084;` par `PORT=8084`.

Dashboard Eureka : <http://localhost:8761>

### Plusieurs instances (montée en charge)

```bash
# Candidat, 2e instance
mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"

# Meeting, 2e instance
$env:PORT=8183; node index.js
```

> Candidat utilise une base H2 en mémoire : chaque instance possède ses propres données.

## API Gateway

Point d'entrée unique : **<http://localhost:8085>**

### Routes

| Chemin via la Gateway | Cible | Exemple |
|---|---|---|
| `/candidat/**` | `lb://candidat` | `GET /candidat/1` |
| `/jobs/**` | `lb://job` | `GET /jobs/1` |
| `/api/meetings/**` | `lb://meeting` | `GET /api/meetings/hello` |
| `/api/notifications/**` | `lb://notification` | `GET /api/notifications/hello` |
| `/candidat/v3/api-docs`, `/jobs/v3/api-docs` | réécrites vers `/v3/api-docs` du service | documentation OpenAPI |

Chaque route = **prédicat (Path) + filtre(s) + URI**. `lb://` demande à Spring Cloud LoadBalancer de choisir une instance enregistrée dans Eureka.

### Modes de configuration

| Mode | Activation | Description |
|---|---|---|
| Dynamique (défaut) | – | Routes `lb://…` résolues via Eureka, load balancing automatique |
| Statique | `-Dspring-boot.run.profiles=static` | Routes vers `http://localhost:8081/8082`, sans Eureka |
| Random (Candidat) | `-Dspring-boot.run.profiles=random-lb` | Stratégie Random appliquée au seul service Candidat |

### Observer le load balancing

1. Lancer deux instances de Candidat (8081 et 8091), puis la Gateway.
2. Appeler plusieurs fois `GET http://localhost:8085/candidat/instance` : le port renvoyé change selon l'instance choisie.
3. Les logs DEBUG de la Gateway (`org.springframework.cloud.gateway`, `reactor.netty.http.client`) indiquent l'instance sélectionnée.
4. Relancer la Gateway avec le profil `random-lb` et comparer la répartition.

### Documentation Swagger / OpenAPI

| Cible | URL |
|---|---|
| **Portail unifié (Gateway)** | <http://localhost:8085/swagger-ui.html> |
| Candidat (direct) | <http://localhost:8081/swagger-ui.html> |
| Job (direct) | <http://localhost:8082/swagger-ui.html> |

### Tests Postman

Importer `Atelier_API_Gateway.postman_collection.json` (variable `gateway` = `http://localhost:8085`) : 7 requêtes passant par la Gateway, avec tests sur le statut 200 et le corps JSON.

## Atelier 3 : Communication synchrone (Eureka + OpenFeign)

Nouveau microservice **Candidature** (`candidature/candidature`, port **8086**, nom Eureka `CANDIDATURE`) : un candidat postule à une offre. Candidature ne stocke que des identifiants (`candidateId`, `jobId`) et **demande** le candidat à CANDIDAT et l'offre à JOB par HTTP, avec **OpenFeign**, en retrouvant les services **par leur nom dans Eureka** (aucune URL ni aucun port en dur).

```
Client ──► candidature :8086 ──OpenFeign──► candidat :8081   GET /candidat/{id}
                          └────OpenFeign──► job      :8082   GET /jobs/{id}
              (adresses résolues par Eureka :8761 + Spring Cloud LoadBalancer)
```

> Adaptation au dépôt : l'énoncé utilise `/mic1/candidates/{id}` et `/api/jobs/{id}` ; ici les contrôleurs existants sont `/candidat/{id}` et `/jobs/{id}`, les clients Feign pointent donc vers ces chemins. Le microservice **Job** a reçu un champ `available` et `PATCH /jobs/{id}/availability?available=true|false` (nécessaires à la règle 3).

### Clients Feign

| Client | Service Eureka | Appel |
|---|---|---|
| `CandidatClient` | `candidat` | `GET /candidat/{id}` |
| `JobClient` | `job` | `GET /jobs/{id}` |

### API Candidature

| Méthode | URL | Description |
|---|---|---|
| GET | `/mic3/candidature/candidat/{id}` | Démonstration : candidat récupéré via Feign |
| GET | `/mic3/candidature/applications` | Liste (filtres optionnels `candidateId`, `jobId`) |
| GET | `/mic3/candidature/applications/{id}` | Candidature enrichie (candidat + job, 2 appels Feign) |
| POST | `/mic3/candidature/applications` | Postuler : `{"candidateId":1,"jobId":1,"motivation":"..."}` |
| PUT | `/mic3/candidature/applications/{id}` | Modifier la motivation ou la date |
| DELETE | `/mic3/candidature/applications/{id}` | Retirer une candidature (204) |

Swagger : <http://localhost:8086/swagger-ui.html>

### Règles métier (POST)

| # | Règle | Sinon |
|---|---|---|
| 1 | Le candidat doit exister | 404 |
| 2 | Le job doit exister | 404 |
| 3 | Le job doit être disponible (`available = true`) | 409 |
| 4 | Un candidat ne postule qu'une fois au même job (contrainte d'unicité `candidateId, jobId`) | 409 |
| 5 | `applicationDate` ne peut pas être dans le futur (date du jour par défaut) ; la motivation est obligatoire | 400 |

### Erreurs distantes

| Situation | Exception | Réponse |
|---|---|---|
| Candidat ou job introuvable | `FeignException.NotFound` | 404 Not Found |
| Service arrêté ou absent d'Eureka | `RetryableException` / `FeignException` (503) | 503 Service Unavailable |
| JSON illisible pour le DTO | `DecodeException` | 502 Bad Gateway |

### Lancer et tester

Ordre : Eureka, Candidat, Job, puis Candidature (attendre ~30 s que CANDIDAT et JOB apparaissent dans le dashboard Eureka).

```bash
cd candidature/candidature
mvnw.cmd spring-boot:run
```

Script de test PowerShell (scénarios 1 à 4 de l'énoncé) : `candidature/tests-atelier3.ps1`. Redémarrer Candidature entre deux exécutions (base H2 en mémoire, sinon le scénario 1 renvoie 409).

| N° | Scénario | Résultat attendu |
|---|---|---|
| 1 | Postuler avec un candidat et un job existants | 201 |
| 2 | Postuler une deuxième fois au même job | 409 |
| 3 | Fermer le job (`PATCH /jobs/{id}/availability?available=false`) puis postuler | 409 |
| 4 | Postuler avec un `candidateId` inexistant | 404 |
| 5 | Arrêter Candidat, attendre son retrait d'Eureka, puis postuler | 503 |
| 6 | Console de Candidature : lignes `---> GET http://candidat/...` | appels Feign visibles |

## Structure du dépôt

```
.
├── eureka/eureka/            Serveur de découverte
├── condidat/condidat/        Microservice Candidat (JPA + H2)
├── job/job/                  Microservice Job
├── candidature/candidature/  Microservice Candidature (OpenFeign)
├── meeting/                  Microservice Node.js
├── notification/             Microservice Python
├── gateway/gateway/          API Gateway
├── Atelier_API_Gateway.postman_collection.json
└── dashboard.png.png         Capture du dashboard Eureka
```

## Dashboard Eureka

![Dashboard Eureka](dashboard.png.png)

## Dépannage

| Problème | Piste |
|---|---|
| `503` / `Unable to find instance for candidat` via la Gateway | Candidat n'est pas (encore) enregistré : attendre ~30 s ou vérifier le dashboard |
| Un service n'apparaît pas dans Eureka | Vérifier `eureka.client.service-url.defaultZone` et que Eureka est lancé en premier |
| Port déjà utilisé | Changer `server.port` ou arrêter le processus qui l'occupe |
| Swagger « Try it out » appelle le mauvais port | Vérifier `server.forward-headers-strategy=framework` dans le microservice |
| Erreur de dépendance au build | Vérifier les versions Spring Boot / Spring Cloud / springdoc dans les `pom.xml` |

## Références

- [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway)
- [Spring Cloud Netflix (Eureka)](https://spring.io/projects/spring-cloud-netflix)
- [Spring Cloud LoadBalancer](https://docs.spring.io/spring-cloud-commons/reference/spring-cloudcommons/loadbalancer.html)
- [springdoc-openapi](https://springdoc.org) · [Postman](https://learning.postman.com)
