# Architecture orientée services et APIs

Dépôt regroupant les travaux pratiques et le mini-projet réalisés dans le cadre du module **Architecture orientée services et APIs** (Master DevOps et Cloud Computing — S3).

## Organisation du dépôt

```text
architecture-orientee-services-apis/
├── TP1/
│   ├── Exercice-1/                 # API REST de calcul (somme)
│   ├── Exercice-2/                 # API REST CRUD avec H2 et OpenAPI
│   └── Exercice-3/                 # Microservices Filière & Étudiant (MySQL + REST synchrone)
├── TP2/
│   ├── Exercice-1/                 # Service d'authentification JWT RS256
│   └── Exercice-2/                 # Resource Server sécurisé par JWT RSA
├── Projet/
│   ├── auth-service/               # Authentification JWT RS256 et publication JWKS
│   ├── filiere-service/            # CRUD Filière (MySQL) et producteur Kafka
│   └── etudiant-service/           # CRUD Étudiant (MySQL), consommateur Kafka et projection locale
├── .gitignore
└── README.md
```

## Contenu des travaux pratiques

### TP1 — API RESTful, persistance et communication synchrone
- **Exercice 1 (`TP1/Exercice-1/`) :** exposition d'endpoints RESTful avec Spring Boot pour le calcul de la somme et la validation des opérandes.
- **Exercice 2 (`TP1/Exercice-2/`) :** API REST CRUD de gestion de comptes bancaires adossée à une base embarquée H2, avec DTOs, mapping et documentation OpenAPI/Swagger.
- **Exercice 3 (`TP1/Exercice-3/`) :** découpage en deux microservices (`filiere-service` et `etudiant-service`) utilisant deux bases MySQL distinctes avec enrichissement synchrone via `RestClient`.

### TP2 — Sécurité OAuth2 et JWT
- **Exercice 1 (`TP2/Exercice-1/`) :** service d'authentification stateless signant des Access Tokens et Refresh Tokens en RS256 à l'aide d'une paire de clés RSA.
- **Exercice 2 (`TP2/Exercice-2/`) :** sécurisation de l'API de gestion des comptes en tant que Resource Server OAuth2 validant les jetons JWT RS256 via la clé publique RSA et contrôlant les rôles `ADMIN` et `USER`.

## Architecture générale du mini-projet (`Projet/`)

Le mini-projet met en œuvre une architecture distribuée composée de trois microservices Spring Boot autonomes :

- **`auth-service` (port `9001`) :** authentifie les utilisateurs (`ADMIN`, `USER`), signe les jetons JWT en RS256 et publie la clé publique au format JWKS (`/.well-known/jwks.json`).
- **`filiere-service` (port `8081`) :** gère les filières dans la base `filiere_db` et publie les événements `CREATED`, `UPDATED` et `DELETED` dans le topic Kafka `faculte.filieres.v1` après commit SQL (`AFTER_COMMIT`).
- **`etudiant-service` (port `8082`) :** gère les étudiants dans la base `etudiant_db`, consomme les événements Kafka pour maintenir une projection locale (`filieres_snapshot`) et enrichit les réponses REST sans aucun appel HTTP synchrone vers `filiere-service`.

Les fichiers sensibles locaux (`application-local.properties` et clés `*.pem`) sont exclus du suivi Git ; des fichiers modèles `application-local.properties.example` sont fournis pour la configuration locale.

## Technologies utilisées

- **Langage et runtime :** Java 21
- **Framework :** Spring Boot, Spring Web, Spring Data JPA, Spring Security, OAuth2 Resource Server, Spring for Apache Kafka
- **Build :** Apache Maven
- **Bases de données :** H2, MySQL 8
- **Messagerie événementielle :** Apache Kafka (KRaft)
- **Documentation API :** Springdoc OpenAPI / Swagger UI
