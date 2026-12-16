# Atelier Eureka & API Gateway — Applications Web Distribuées

Architecture microservices polyglotte (Java, Node.js, Python) : un serveur de découverte **Eureka** et une **API Gateway** (Spring Cloud Gateway) comme point d'entrée unique.

## Équipe

- Mouhamed Salem
- AbdelMalek Louati
- Souhail Sboui
- Nayssen Kssissa
- Ayette Boubaya
- Mariem Bouglia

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
| 4 | Meeting | `cd meeting` → `npm install` → `node index.js` |
| 5 | Notification | `cd notification` → `pip install -r requirements.txt` → `$env:PORT=8084; uvicorn main:app --port 8084` |

Sous Linux/macOS, remplacer `mvnw.cmd` par `./mvnw` et `$env:PORT=8084;` par `PORT=8084`.

Dashboard Eureka : <http://localhost:8761>

## Docker Compose

Docker Desktop avec Docker Compose v2 permet de lancer les cinq services présents dans ce dépôt (`eureka`, `candidat`, `job`, `meeting` et `notification`) dans un seul réseau. Ces noms sont utilisés comme hôtes internes ; les services s'enregistrent auprès d'Eureka avec des adresses accessibles depuis les conteneurs. Le module Gateway décrit dans l'architecture ci-dessous n'est pas présent dans cette branche et n'est donc pas lancé par Compose.

```powershell
docker compose up --build
```

Les services exposés sont Eureka (`8761`), Candidat (`8081`), Job (`8082`), Meeting (`8083`) et Notification (`8084`). Vérifier l'enregistrement sur <http://localhost:8761>, puis tester les API directement, par exemple `http://localhost:8081/candidats/` et `http://localhost:8083/api/meetings/hello`.

Pour arrêter les conteneurs, utiliser `docker compose down`.

### Publier les images sur Docker Hub

```powershell
$env:DOCKERHUB_USERNAME = "votre-utilisateur-dockerhub"
docker login
docker compose build
docker compose push
```

Pour lancer les images publiées sur une machine distante (par exemple KillerCoda), définir `DOCKERHUB_USERNAME`, puis utiliser le fichier sans configuration `build` :

```bash
export DOCKERHUB_USERNAME=votre-utilisateur-dockerhub
docker compose -f docker-compose.cloud.yml up -d
```

Le document PDF de l'atelier est local et exclu de Git.

### Plusieurs instances (montée en charge)

```bash
# Candidat, 2e instance
mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"

# Meeting, 2e instance
$env:PORT=8183; node index.js
```

> Candidat utilise une base H2 en mémoire : chaque instance possède ses propres données.

## API Gateway

> Le module Gateway n'est pas présent dans cette branche ; les routes et commandes ci-dessous décrivent l'architecture prévue, mais ne sont pas exécutables dans ce checkout.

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

## Structure du dépôt

```
.
├── eureka/eureka/            Serveur de découverte
├── condidat/condidat/        Microservice Candidat (JPA + H2)
├── job/job/                  Microservice Job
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
