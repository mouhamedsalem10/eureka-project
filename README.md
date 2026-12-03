\# Atelier Eureka - Applications Web Distribuées



\## Équipe

\Mouhamed salem

\AbdelMalek Louati 

\Souhail Sboui

\Nayssen Kssissa

\Ayette Boubaya

\Mariem Bouglia



\## Architecture

| Microservice | Technologie | Port | Nom dans Eureka |

|---|---|---|---|

| Eureka Server | Spring Boot | 8761 | - |

| Candidat | Spring Boot + H2 | 8081 | CANDIDAT |

| Job | Spring Boot | 8082 | JOB |

| Meeting | Node.js / Express | 8083 | MEETING |

| Notification | Python / FastAPI | 8084 | NOTIFICATION |
| **API Gateway** | Spring Cloud Gateway | 8085 | GATEWAY |



\## Lancement

1\. Eureka : `cd eureka` puis `mvnw.cmd spring-boot:run`

2\. Candidat / Job : idem

3\. Meeting : `cd meeting`, `npm install`, `node index.js`

&#x20;  (2ème instance : `$env:PORT=8183; node index.js`)

4\. Notification : `cd notification`, `pip install -r requirements.txt`,

&#x20;  `$env:PORT=8084; uvicorn main:app --port 8084`



\## Dashboard Eureka

!\[Dashboard Eureka](dashboard.png)



## API Gateway (Atelier n°6)

Point d'entrée unique : `http://localhost:8085`

| Route Gateway | Service cible (Eureka) |
|---|---|
| `/candidat/**` | `lb://candidat` |
| `/jobs/**` | `lb://job` |
| `/api/meetings/**` | `lb://meeting` |
| `/api/notifications/**` | `lb://notification` |

- Lancement : `cd gateway/gateway` puis `mvnw.cmd spring-boot:run` (après Eureka, Candidat, Job).
- Config **statique** (Partie 2, sans Eureka) : `-Dspring-boot.run.profiles=static`
- **Load balancing Random** pour Candidat (Partie 3, Q3) : `-Dspring-boot.run.profiles=random-lb`
  (par défaut : Round Robin, à vérifier dans les logs, Q2.b)
- 2e instance de Candidat : `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"`
  puis `GET http://localhost:8085/candidat/instance` plusieurs fois.
- Swagger unifié : http://localhost:8085/swagger-ui.html
- Postman : importer `Atelier_API_Gateway.postman_collection.json`
