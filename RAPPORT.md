# Rapport d'architecture — Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, architectures logicielles évoluées, IIT.

## 1. Introduction et cahier des charges

L'établissement doit suivre les étudiants en stage : qui part dans quelle entreprise, quel enseignant encadre, où en est le travail, et quels retours ont été faits. Trois acteurs utilisent la même application, avec des droits différents.

L'administrateur pédagogique gère les étudiants, les enseignants et les entreprises d'accueil. Il ouvre un stage, affecte un encadrant et consulte les volumes et la progression. L'enseignant encadrant ne voit que ses étudiants. Il planifie les réunions, rédige des observations et des recommandations, valide ou renvoie les étapes, puis valide le stage lorsque les cinq étapes sont acceptées. L'étudiant consulte son dossier, déclare son avancement, dépose un lien vers un livrable et lit les observations.

Exigences non fonctionnelles retenues : séparation des responsabilités, une seule base relationnelle, authentification par rôle, validation des saisies, messages d'erreur explicites, et un déploiement reproductible avec Docker. L'application tourne en local sur le MySQL de XAMPP.

## 2. Architecture logicielle

Le style retenu est une architecture en couches, dans un seul processus Spring Boot. Le navigateur parle soit aux contrôleurs MVC (pages Thymeleaf générées côté serveur), soit à l'API REST consommée par les tableaux CSR du tableau de bord. Les deux entrées appellent les mêmes services. Les services portent les règles et s'appuient sur Spring Data JPA.

Ce choix évite de dupliquer le métier entre l'écran classique et l'écran JavaScript. Il reste simple à expliquer, à tester et à faire évoluer : un nouveau canal (mobile, par exemple) réutiliserait l'API sans réécrire les règles.

Découpage logique :

- `entity`, `repository` : modèle et persistance
- `service` : règles métier, sécurité applicative, statistiques
- `web` : pages SSR
- `api` : endpoints REST et DTO
- `security`, `config` : authentification, données de démonstration
- `dto` : formulaires partagés par le MVC et le JSON

Découpage physique : un jar Spring Boot, une base MariaDB/MySQL, des fichiers statiques CSS et JavaScript servis par l'application. En Docker, la base et l'application sont deux conteneurs.

```mermaid
flowchart LR
    navigateur[Navigateur]
    ssr[Contrôleurs MVC Thymeleaf]
    csr[Tableaux CSR du tableau de bord]
    api[API REST]
    services[Services métier]
    jpa[Spring Data JPA]
    db[(MariaDB / MySQL)]
    navigateur --> ssr
    navigateur --> csr
    csr --> api
    ssr --> services
    api --> services
    services --> jpa
    jpa --> db
```

## 3. Conception UML

### Paquetages

```mermaid
flowchart TB
    web[web]
    api[api]
    service[service]
    repository[repository]
    entity[entity]
    dto[dto]
    security[security]
    web --> service
    web --> dto
    api --> service
    api --> dto
    service --> repository
    service --> entity
    service --> security
    repository --> entity
```

Les pages ne connaissent pas les dépôts. L'API ne contient pas de règle métier : elle traduit la requête, appelle le service et renvoie un DTO.

### Classes métier

Un utilisateur porte l'identifiant, le mot de passe et le rôle. Un étudiant ou un enseignant possède exactement un utilisateur. Un stage relie un étudiant, une entreprise et, lorsqu'il est affecté, un enseignant. Le stage possède ses étapes, réunions, observations, livrables et déclarations d'avancement. Un étudiant n'a qu'un stage : la colonne `etudiant_id` est unique.

```mermaid
classDiagram
    class Utilisateur
    class Etudiant
    class Enseignant
    class Entreprise
    class Stage
    class EtapeStage
    class ReunionSuivi
    class Observation
    class Livrable
    class Avancement
    Utilisateur "1" <-- "1" Etudiant
    Utilisateur "1" <-- "1" Enseignant
    Etudiant "1" <-- "0..1" Stage
    Enseignant "1" <-- "*" Stage
    Entreprise "1" <-- "*" Stage
    Stage "1" *-- "5" EtapeStage
    Stage "1" *-- "*" ReunionSuivi
    Stage "1" *-- "*" Observation
    Stage "1" *-- "*" Livrable
    Stage "1" *-- "*" Avancement
    EtapeStage "1" <-- "0..*" Observation
    EtapeStage "1" <-- "0..*" Livrable
    EtapeStage "1" <-- "0..*" Avancement
```

Les cinq étapes (cadrage, conception, réalisation, rapport, soutenance) sont créées avec le stage. Leur statut passe de « à faire » à « en cours », « soumise », « validée » ou « à reprendre ». Le stage lui-même est planifié, en cours, suspendu, terminé ou validé. La validation finale est refusée tant qu'une étape n'est pas validée.

### Séquence SSR — l'étudiant déclare son avancement

```mermaid
sequenceDiagram
    actor Etudiant
    participant Page as Thymeleaf
    participant Web as EtudiantController
    participant Suivi as SuiviService
    participant DB as Base
    Etudiant->>Page: formulaire d'avancement
    Page->>Web: POST /etudiant/avancements
    Web->>Suivi: declarerAvancement
    Suivi->>DB: charge le stage de l'étudiant connecté
    Suivi->>DB: enregistre la déclaration et met à jour l'étape
    Web-->>Etudiant: redirection et message
```

Le contrôleur ne décide pas si le stage est ouvert. Le service refuse le dépôt lorsque le stage n'est pas en cours, et il n'accepte une étape que si elle appartient à ce stage.

### Séquence CSR — l'administrateur ajoute une entreprise

```mermaid
sequenceDiagram
    actor Administrateur
    participant JS as Tableaux CSR
    participant API as API REST
    participant Entreprises as EntrepriseService
    participant DB as Base
    Administrateur->>JS: Ajouter, puis Créer l'entreprise
    JS->>API: POST /api/entreprises
    API->>Entreprises: creer
    Entreprises->>DB: vérifie puis enregistre l'entreprise
    API-->>JS: entreprise créée
    JS->>API: GET /api/tableau
    API-->>JS: tableaux rafraîchis
```

Les tableaux CSR ne reçoivent jamais les entités JPA. Ils reçoivent des DTO, ce qui évite les cycles JSON et masque les mots de passe.

### Déploiement

```mermaid
flowchart LR
    utilisateur[Navigateur]
    subgraph machine[Poste ou hôte Docker]
        app[Jar Spring Boot :8080]
        mysql[(MySQL XAMPP :3306)]
    end
    utilisateur --> app
    app --> mysql
```

Avec Docker Compose, l'application est publiée sur le port 8081 et MariaDB sur le port 3307, afin de ne pas entrer en conflit avec XAMPP.

## 4. Réalisation technique

Technologies : Java 17, Spring Boot 3.4, Spring MVC, Thymeleaf, Spring Security, Spring Data JPA, Bean Validation, MariaDB via le connecteur MySQL, H2 pour les tests.

Persistance : `ddl-auto=update`. Les mots de passe sont hachés avec BCrypt. Les suppressions d'un étudiant, d'un enseignant ou d'une entreprise sont refusées s'il reste un stage rattaché. La suppression d'un stage retire d'abord les liens vers les étapes, puis le dossier et son suivi.

Principaux endpoints, tous authentifiés :

| Méthode | Chemin | Rôle |
| --- | --- | --- |
| GET | `/api/tableau` | session en cours, données filtrées |
| POST, PUT, DELETE | `/api/etudiants`, `/api/enseignants`, `/api/entreprises`, `/api/stages` | administrateur |
| POST | `/api/stages/{id}/reunions` et `/observations` | encadrant affecté |
| POST | `/api/etapes/{id}/decision` et `/api/stages/{id}/cloture` | encadrant affecté |
| POST | `/api/avancements` et `/api/livrables` | étudiant du stage |

La validation Bean Validation renvoie les champs en erreur à l'API. Les règles de gestion (doublon, stage déjà ouvert, étape déjà validée, mauvais encadrant) deviennent un message lisible, en JSON pour l'API et dans la page pour le MVC.

## 5. Collaboration et intégration

Le code est déjà rangé comme le prévoit le sujet, pour un travail à trois :

- étudiant 1 : `web` et `templates`, formulaires et navigation SSR
- étudiant 2 : `api`, `dto` de réponse et `static/js/tableaux.js`
- étudiant 3 : `entity`, `repository`, `service`, Docker et tests de persistance

Organisation Git suggérée : `main` protégée, une branche par lot (`feature/ssr`, `feature/api-csr`, `feature/metier`), pull requests vers `main`, relecture croisée. Les conflits les plus probables concernent `StageService` et les templates de dossier : on les limite en ne laissant le métier que dans `service` et la présentation dans `web` ou `api`.

## 6. Tests et déploiement

`ParcoursStageTest` vérifie la page de connexion, l'unicité du stage, les cinq étapes, la soumission puis la validation d'une étape, le refus d'un encadrant non affecté, la suppression en cascade du suivi, et la création d'un étudiant par l'API. Les tests s'exécutent sur H2 avec le profil `test`, sans écrire dans XAMPP.

Installation locale : démarrer MySQL dans XAMPP, lancer `mvn spring-boot:run`, ouvrir http://localhost:8080. Les comptes de démonstration sont créés au premier démarrage sur une base vide. Installation conteneurisée : `docker compose up --build`, puis http://localhost:8081.

La vidéo de présentation reste à enregistrer à partir de l'application lancée : connexion des trois rôles, affectation d'un stage, réunion et observation, dépôt d'un livrable, puis l'ajout d'une entreprise depuis les tableaux CSR du tableau de bord.
