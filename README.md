# Station de ski — architecture microservices (Spring Cloud)

Refonte du monolithe `GL5-G2-StationSki` (branche `feature/sahar-saidani`) en **4 microservices métier** + l'infrastructure
Spring Cloud vue en TP (Config Server, Eureka, Gateway), avec résilience (Resilience4j), supervision
(Micrometer / Prometheus / Grafana / Zipkin) et **CQRS avec Axon** pour les paiements.

## 1. Découpage en 4 microservices

| Service | Port | Base MySQL | Responsabilité (contexte métier) | Entités |
|---|---|---|---|---|
| **skier-service** | 8081 | `skier_db` | Clients de la station | Skier, Subscription, Piste (+ table `excursion`) |
| **course-service** | 8082 | `course_db` | Offre pédagogique et planning | Course, Instructor, InstructorAvailability, PlanningSlot |
| **registration-service** | 8083 | `registration_db` | Inscriptions aux créneaux (règles d'âge, conflits, capacité) | Registration, ResourceLock |
| **payment-service** | 8084 | `payment_db` + Axon Server | Paiements, remboursements, reçus (**CQRS / Event Sourcing**) | PaymentView, RefundView (modèle de lecture) |

Infrastructure : `config-server` (8888), `eureka-server` (8761), `gateway-service` (8080).

**Pourquoi ce découpage ?** Chaque service regroupe des données qui évoluent ensemble et possède sa base
(*database per service*). Les liens JPA qui traversaient les domaines ont été remplacés par des **références par
identifiant** : `Registration` ne pointe plus vers `Skier`/`Course`/`PlanningSlot` mais stocke `skierId`, `courseId`,
`slotId` (+ une copie des horaires du créneau pour les contrôles de conflit sans appel réseau) ; `Payment` stocke
`skierId`/`subscriptionId` et un instantané (nom du skieur, abonnement) pris à la création.

```
                         ┌────────────┐   ┌──────────────┐
   Frontend / Postman ─► │  Gateway   │──►│ Eureka (8761)│◄── tous les services s'y enregistrent
   (/stationSki/...)     │   :8080    │   └──────────────┘
                         └─────┬──────┘   ┌──────────────┐
          lb://                │          │Config (8888) │──► config-repo/*.yml
   ┌─────────────┬─────────────┼───────┬──┴───────────┐  └──────────────┘
   ▼             ▼             ▼       ▼
 skier-service  course-service  registration-service  payment-service ──► Axon Server
   (skier_db)    (course_db)      (registration_db)    (payment_db)        (événements)
      ▲  │  ▲  ▲        │  ▲            │  │                │
      │  └──┼──┼────────┼──┼────────────┘  └────────────────┘ appels REST synchrones
      └─────┴──┴────────┴──┘  (Feign + Resilience4j ; RestTemplate @LoadBalanced pour payment)
```

### Communications synchrones (REST) et compensations

| Appelant → Appelé | Pourquoi | Mécanisme |
|---|---|---|
| skier → registration, payment | refuser la suppression d'un skieur / abonnement ayant un historique | OpenFeign (`/…/internal/…/exists`) |
| skier → registration | `POST /skier/addAndAssign/{course}` : inscrire sur le prochain créneau | OpenFeign ; **compensation** : si l'inscription est refusée (4xx), le skieur créé est supprimé |
| course → registration | cours/créneau avec inscriptions ? lister les inscriptions d'un cours ; annuler les inscriptions d'un créneau annulé | OpenFeign |
| registration → skier | date de naissance (règle d'âge 16 ans), existence du skieur | OpenFeign |
| registration → course | détail du créneau, prochain créneau, statut OPEN/FULL, cours d'un moniteur | OpenFeign |
| payment → skier | skieur, abonnement et affectation abonnement ↔ skieur | `RestTemplate` `@LoadBalanced` (TP4) |

Les routes `/…/internal/**` sont **bloquées par la gateway** (404) : elles ne servent qu'entre services.
Le monolithe verrouillait des lignes (`PESSIMISTIC_WRITE`) de plusieurs tables ; `registration-service` utilise désormais
des verrous applicatifs (`ResourceLock` : `skier:{id}`, `slot:{id}`) pour sérialiser les inscriptions concurrentes.

Les URLs publiques sont **identiques au monolithe** (le frontend Angular fonctionne sans modification, via
`/stationSki/**` réécrit par la gateway).

## 2. Couverture du cahier des charges (DS) et des TP

| Exigence | Où |
|---|---|
| TP « Découverte Microservices » : Config Server, Eureka, Gateway, services Spring Boot **3.1.5**, Spring Cloud **2022.0.4**, JDK 17 | `backend/config-server/`, `backend/eureka-server/`, `backend/gateway-service/`, `backend/pom.xml` |
| Configuration centralisée (fichiers par service) | `backend/config-server/src/main/resources/config-repo/` (mode `native` par défaut ; mode **Git** du TP : `SPRING_PROFILES_ACTIVE=git GIT_URI=…`) |
| Base de données indépendante par service | 4 bases MySQL (`infra/mysql/init.sql`) |
| Communication REST : RestTemplate / `@FeignClient` | Feign (skier, course, registration) ; RestTemplate (payment) |
| **Retry** 3 fois, pause 500 ms | `config-repo/application.yml` → `resilience4j.retry` |
| **Rate Limiter** 5 req/s | `resilience4j.ratelimiter` |
| **Circuit Breaker** | `resilience4j.circuitbreaker` (+ celui de la gateway) |
| **Fallback** | méthodes `*Fallback` des classes `*Gateway` ; `/fallback` côté gateway → réponse 503 JSON |
| 5 types de défaillances | disponibilité (service arrêté → retry/CB/fallback 503) ; temps de réponse (`readTimeout` 5 s Feign et RestTemplate) ; réponses incorrectes (réponse vide/invalide → `IllegalStateException` rejouée puis repli) ; erreurs réseau (`connectTimeout` 2 s, URL inconnue) ; dépendance externe (base inaccessible → `DataAccessException`/503) |
| Erreurs métier (4xx) jamais rejouées ni comptées par le Circuit Breaker | `ignoreExceptions: BusinessException` + `DownstreamErrors` |
| Micrometer + **Prometheus** | `/actuator/prometheus` sur chaque service |
| **Grafana** | `infra/grafana` (datasource + tableau de bord provisionnés) |
| **Zipkin** (traçabilité) | `micrometer-tracing-bridge-brave` + `zipkin-reporter-brave`, échantillonnage 1.0 |
| **TP4 équilibrage de charge** | Ribbon étant retiré de Spring Cloud 2022, c'est **Spring Cloud LoadBalancer** qui est utilisé avec la même annotation `@LoadBalanced` sur `RestTemplate` (payment) et via Feign (autres). Test : `GET /{service}/instance` |
| **TP CQRS + Axon + MySQL** | `backend/payment-service/…/cqrs` : commandes, événements, `PaymentAggregate`, `PaymentProjection` (`@EventHandler` + `@QueryHandler`), contrôleurs commandes / requêtes séparés, Axon Server en Docker, profil `mysql-eventstore` pour stocker les événements dans MySQL |
| TP2 « étude de cas » : Spring **Scheduler** toutes les 15 s | `SkierSchedulers.listePistesParCouleur()` (pistes par couleur) |
| TP2 : Spring **AOP** | `RegistrationAspect` (message quand la capacité est dépassée + mesure de durée) |
| TP2 : montant récupéré / entité « la plus active » | `GET /payments/stats/collected?method=CARD` ; `GET /registration/mostActiveSkier` |
| Tests unitaires | `common-lib`, `skier`, `course`, `registration` (Mockito), `payment` (règles + `AggregateTestFixture` d'axon-test) |

### CQRS dans payment-service

```
POST /payments ─► RecordPaymentCommand ─► PaymentAggregate ─► PaymentRecordedEvent ─┐
PUT  /payments/{id}/status ─► ChangePaymentStatusCommand ─► PaymentStatusChangedEvent ├─► Axon Server (event store)
POST /payments/{id}/refunds ─► RefundPaymentCommand ─► PaymentRefundedEvent ─────────┘            │
                                                                                                  ▼
GET /payments/** ─► QueryGateway ─► PaymentProjection (@QueryHandler) ◄── @EventHandler (tracking processor) ─► MySQL
```

Les règles (PENDING→PAID/FAILED, remboursement ≤ montant restant…) sont dans `PaymentRules`, appliquées à la fois
en pré-validation (bon code HTTP) et dans l'agrégat (source de vérité en cas de concurrence). La projection étant
asynchrone, une écriture attend brièvement (≤ 5 s) que son effet soit visible avant de répondre.

## 3. Structure du dépôt

```
GL5-G2-StationSki/
├── pom.xml                      # agrégateur : ouvrir la racine dans IntelliJ importe tout le backend
├── docker-compose.yml           # toute la stack (infra + 7 services Spring + frontend)
├── Jenkinsfile                  # CI/CD : build, tests, JaCoCo, Sonar (option), images, déploiement
├── .run/                        # configurations d'exécution IntelliJ (1 par service + "All services")
├── .env.example                 # MYSQL_ROOT_PASSWORD
├── backend/                     # projet Maven multi-modules (parent : stationski-parent)
│   ├── pom.xml                  # Spring Boot 3.1.5, Spring Cloud 2022.0.4, plugins communs
│   ├── mvnw, mvnw.cmd, .mvn/    # Maven Wrapper (Maven 3.9.9)
│   ├── Dockerfile               # image unique, paramétrée par --build-arg MODULE=<service>
│   ├── lombok.config
│   ├── common-lib/              # exceptions, gestion d'erreurs REST, endpoint /instance (auto-config)
│   ├── config-server/   (8888)  # + src/main/resources/config-repo/*.yml
│   ├── eureka-server/   (8761)
│   ├── gateway-service/ (8080)
│   ├── skier-service/   (8081)
│   ├── course-service/  (8082)
│   ├── registration-service/ (8083)
│   └── payment-service/ (8084)  # CQRS + Axon
├── frontend/                    # Angular 21 + nginx (proxy /stationSki → gateway)
├── infra/                       # mysql/init.sql, prometheus/, grafana/
├── postman/                     # collection de tests
├── k8s/  terraform/             # (dossiers existants du dépôt)
```

Chaque module suit l'arborescence Maven standard : `src/main/java`, `src/main/resources`, `src/test/java`.

Plugins Maven configurés dans `backend/pom.xml` : `maven-compiler-plugin` (Java 17 + Lombok en *annotation
processor*), `maven-enforcer-plugin` (JDK ≥ 17, Maven ≥ 3.6.3), `maven-surefire-plugin` (JUnit 5),
`jacoco-maven-plugin` (rapport `target/site/jacoco/index.html` + XML pour Sonar), `spring-boot-maven-plugin`
(jar exécutable + `build-info`), `sonar-maven-plugin`. Les jars produits s'appellent `<module>.jar`.

## 4. Lancer le projet

### 4.1 Avec Docker (recommandé)
Prérequis : Docker Desktop (Compose v2, BuildKit activé par défaut). Prévoir ~6 Go de RAM pour Docker.
```bash
docker compose up --build -d          # 1er lancement : 5 à 10 min (téléchargement des dépendances Maven)
docker compose ps                     # attendre que config-server et eureka-server soient "healthy"
docker compose logs -f skier-service  # suivre un service
docker compose up -d --scale skier-service=2      # 2 instances pour tester l'équilibrage
docker compose down                   # arrêter (ajouter -v pour effacer les bases)
```
| Outil | URL |
|---|---|
| Frontend Angular | http://localhost:4200 |
| API via la gateway | http://localhost:8080/stationSki/skier/all |
| Eureka | http://localhost:8761 |
| Config Server | http://localhost:8888/skier-service/default |
| Zipkin | http://localhost:9411 |
| Prometheus / Grafana | http://localhost:9090 / http://localhost:3000 (admin/admin) |
| Axon Server | http://localhost:8024 |
| MySQL (depuis la machine) | `localhost:3307`, root / root |

Les services métier démarrent ~30 à 60 s après Eureka ; tant qu'ils ne sont pas enregistrés la gateway répond 503.

### 4.2 Dans IntelliJ IDEA
1. **File → Open…** et choisir le dossier **`GL5-G2-StationSki`** (la racine, pas `backend`). IntelliJ détecte
   le `pom.xml` racine et importe les 9 modules Maven. Sinon : clic droit sur `pom.xml` → *Add as Maven Project*.
2. **File → Project Structure → Project** : SDK = **JDK 17**, Language level = 17.
3. Installer/activer le plugin **Lombok** et cocher *Settings → Build → Compiler → Annotation Processors →
   Enable annotation processing*.
4. Fenêtre **Maven** → *Reload All Maven Projects*, puis `stationski-parent → Lifecycle → verify`
   (ou `cd backend && ./mvnw clean verify`).
5. Démarrer l'infrastructure seule : `docker compose up -d mysql axon-server zipkin`.
6. Lancer la configuration **All services** (menu des Run Configurations, dossier *StationSki*) : elle démarre
   config-server → eureka → les 4 services → gateway. Les variables `DB_URL` pointent vers MySQL Docker (port 3307).

Sans Axon Server : ajouter `SPRING_PROFILES_ACTIVE=mysql-eventstore` à *6. payment-service*.
Plusieurs instances : dupliquer une configuration et ajouter `SERVER_PORT=8091`.

### 4.3 En ligne de commande
```bash
cd backend
./mvnw clean verify                               # compile + tests + couverture (Windows : mvnw.cmd)
./mvnw install -DskipTests                        # installe common-lib dans ~/.m2
./mvnw -pl skier-service spring-boot:run          # puis lancer un service
```

## 5. Scénarios de démonstration

1. **Équilibrage** : lancer 2 instances de `skier-service`, puis `curl http://localhost:8080/skier-service/instance` plusieurs fois → le port change.
2. **Retry + Circuit Breaker + Fallback** : arrêter `registration-service`, puis `DELETE /stationSki/skier/delete/1` → après 3 tentatives (500 ms) la réponse est un **503** « Service 'registration-service' indisponible » ; après ≥ 5 échecs le circuit s'ouvre (`/actuator/circuitbreakers`, Grafana).
3. **Rate Limiter** : rafale de plus de 5 appels/s vers un même service appelé → `RequestNotPermitted` → repli 503.
4. **Compensation** : `POST /skier/addAndAssign/{cours}` vers un cours sans créneau → 409 et le skieur n'est pas conservé.
5. **CQRS** : `POST /payments` → `PUT /payments/{id}/status {"status":"PAID"}` → `POST /payments/{id}/refunds` ; observer les événements dans la console Axon Server et la table `payment` (projection).
6. **Traçabilité** : une inscription (`POST /registration/skier/{s}/slot/{c}`) apparaît dans Zipkin à travers gateway → registration → skier / course.

Une collection Postman est fournie : `postman/StationSki-Microservices.postman_collection.json`.

## 6. Choix et limites à connaître

* `skier` ↔ `registration`/`payment` : il n'y a plus de transaction distribuée ; la cohérence repose sur des **compensations** et sur un refus « fermé » (si l'historique ne peut pas être vérifié, la suppression est refusée avec un 503).
* Les anciennes URLs `/course/{id}/registrations` etc. sont conservées, mais leurs données viennent d'un autre service : si `course-service` est indisponible, les listes d'inscriptions restent servies en **mode dégradé** (sans le détail `planningSlot`).
* Le `Jenkinsfile` cible maintenant le backend multi-modules (build, tests, JaCoCo, Sonar optionnel, images, déploiement compose). Les dossiers `k8s/` et `terraform/` du dépôt d'origine visent encore le monolithe et doivent être adaptés (une image par service : `stationski/<service>`).
* Le Config Server sert les valeurs partagées (résilience, observabilité, timeouts Feign) ; le datasource et le port restent dans l'`application.yml` de chaque service car ils dépendent de l'environnement (un fichier distant primerait sur les variables d'environnement). Le `config-server` reçoit donc les mêmes `EUREKA_URL`/`ZIPKIN_URL` que les services (voir `docker-compose.yml`).
* Schéma : `ddl-auto=update` (le monolithe utilisait `validate` avec un schéma existant). Les données du monolithe ne sont pas migrées automatiquement.
* Sécurité (JWT/OAuth2 à la gateway) non implémentée : non demandée dans les TP fournis.
