# ImmoAgence – Gestion des agences immobilières

Application web de gestion d'agence immobilière en **architecture microservices** (Spring Boot, API REST, Eureka, API Gateway, JWT).
Projet du module *Architecture logiciel* – ENSA Agadir.

## Fonctionnalités
- **Visiteurs et clients** : recherche d'annonces (ville, type, vente/location, budget, chambres), fiche détaillée avec galerie de photos, réservation de visites, envoi et suivi de demandes.
- **Agents** : gestion des propriétaires et des biens, publication d'annonces avec plusieurs photos, suivi des visites et des demandes clients.
- **Administrateur** : gestion des comptes utilisateurs.
- **Sécurité** : authentification JWT, contrôle des rôles (visiteur, client, agent, administrateur) à la passerelle.

## Aperçu
![Page d'accueil](docs/13-accueil.png)
![Fiche d'une annonce](docs/15-fiche-annonce.png)

## Documentation
- [Rapport technique (PDF)](docs/Rapport_Projet_Architecture_Logicielle.pdf)

## Architecture
```
Navigateur ──► API Gateway :8080 (JWT, rôles, interface web)
                 ├─► auth-service     :8081  comptes, connexion, JWT
                 ├─► property-service :8082  propriétaires et biens
                 ├─► listing-service  :8083  annonces, recherche, photos ──Feign──► property-service
                 ├─► visit-service    :8084  visites                      ──Feign──► listing-service
                 └─► request-service  :8085  demandes clients             ──Feign──► listing-service
Eureka Server :8761 (découverte des services) – une base de données par service
```

**Technologies** : Java 17, Spring Boot 3.3, Spring Cloud (Eureka, Gateway, OpenFeign), Spring Data JPA / Hibernate, H2 (local) ou MySQL (Docker), JWT, Maven, HTML/CSS/JavaScript.

## Prérequis
JDK 17 ou 21 et Maven 3.9 (`mvn -v` doit afficher ce JDK). Scripts écrits pour **PowerShell** (Windows).

## Lancement
Depuis la racine du projet :
```powershell
.\scripts\start-all.ps1     # build Maven puis démarrage des 7 modules (option -SkipBuild si les jars existent)
.\scripts\seed.ps1          # données de démonstration (à lancer une seule fois)
.\scripts\stop-all.ps1      # arrêt de tous les services
```
Application : http://localhost:8080 · Registre Eureka : http://localhost:8761

Les bases H2 sont enregistrées dans `data/` et les photos dans `uploads/` (créés à l'exécution, ignorés par Git) : les données survivent à un redémarrage. Lancez toujours les scripts depuis la racine du projet.

**Comptes de démonstration**

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@immo.ma | admin123 |
| Agent | agent@immo.ma | agent123 |
| Client | client@immo.ma | client123 |

## API REST
Toutes les routes passent par la passerelle (`http://localhost:8080/api/...`) ; les routes protégées exigent `Authorization: Bearer <jeton>`.

| Service | Routes principales |
|---|---|
| auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `/api/auth/users` (admin) |
| property | `/api/owners`, `/api/properties` (agent) |
| listing | `GET /api/listings` (recherche publique), `POST/PUT/PATCH/DELETE /api/listings` (agent), `POST /api/listings/{id}/images` |
| visit | `POST /api/visits`, `GET /api/visits`, `PATCH /api/visits/{id}/cancel`, `PATCH /api/visits/{id}/status` (agent) |
| request | `POST /api/requests` (public), `GET /api/requests/mine`, `DELETE /api/requests/mine/{id}`, `GET/PATCH/DELETE /api/requests` (agent) |

Une collection **Postman** prête à l'emploi est fournie dans `postman/ImmoAgence.postman_collection.json` (se connecter d'abord : le jeton est enregistré automatiquement).

## Docker (facultatif)
`Dockerfile` et `docker-compose.yml` sont fournis (MySQL, volumes persistants) : `docker compose up --build`. Ils n'ont pas été exécutés lors des tests du projet, qui ont été réalisés en lancement local.

## Configuration
Variables d'environnement facultatives : `DB_URL`, `DB_USER`, `DB_PASS`, `EUREKA_URL`, `JWT_SECRET` (à changer en production), `UPLOAD_DIR`, `DATA_DIR`.
