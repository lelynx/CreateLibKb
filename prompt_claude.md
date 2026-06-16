# Prompt pour la création de la librairie `kb_sender`

## Contexte

Je souhaite développer une librairie (Kotlin).   
Cette librairie permettra d'envoyer une fiche de connaissance sur un WebService.   
Le fichier `web-service-api.md`, disponible dans l'environnement du projet, documente l'API du service
**web-service-kb** (base URL, modèles de données, endpoints, codes HTTP,
comportement `get_or_create`, formatage Markdown des champs, etc.).

> Réfère-toi à ce fichier pour tous les détails de l'API — je ne les reprends pas ici.

## Objectif

Créer une librairie Kotlin nommée **`kb_sender`**, utilisable comme dépendance
dans n'importe quel projet Android.

## Rôle de la librairie

Envoyer une **fiche de connaissance** au serveur `web-service-kb` afin qu'il
l'enregistre dans sa base de données SQLite.

## Utilisation de la librairie
l'utilisation de cette librairie sera la suivante:   
1-le développeur demande à l'IA de générer une fiche de connaissance.   
2-l'IA va créer une classe de test unitaire.   
3-une focntion de test permettra d'envoyer au web-service cette fiche de connaissance, à l'aide de l'api retrofit   
4-le développeur exécutera la classe de test manuellement.   
5-il vérifiera ensuite, que la fichier est bien disponible dans sa base de données de connaissance.   
Pour tester le fonctionnement de la librairie il suffira d'envoyer une fiche et de vérifier que le test unitaire passe.

## Contraintes strictes

- La librairie ne doit appeler **qu'un seul endpoint**, documenté dans
  `web-service-api.md` :
  - `POST /api/knowledge` (corps JSON de type `KnowledgeItemCreate`,
    header `Content-Type: application/json`, encodage UTF-8).
- Elle **ne doit pas** implémenter ni exposer les autres endpoints du service
  (`GET /knowledge`, `GET/PUT/DELETE /knowledge/{id}`, `/themes`, `/types`,
  `/tags`, etc.).

## Stack technique imposée

- **Retrofit** pour les appels réseau.
- Un convertisseur JSON adapté à Retrofit : **kotlinx.serialization** avec une sérialisation correcte des champs
  optionnels (`description`, `code`, `solution`, `tags` peuvent être absents ou
  `null`).
- Des **fonctions suspend** (coroutines Kotlin) pour l'appel réseau.

## Important — formatage Markdown

Les champs `description`, `solution` et `code` du modèle `KnowledgeItemCreate`
acceptent du contenu au **format Markdown** (titres, listes, gras, blocs de code
avec balise de langage comme ` ```kotlin ... ``` `, retours à la ligne via `\n`,
etc.).

La librairie doit donc traiter ces champs comme de **simples chaînes de
caractères brutes** (`String?`), et les transmettre telles quelles dans le
JSON, **sans les échapper ni les altérer**.

## Ce que je te demande de produire

1. **Structure du module**
   La structure d'un module de librairie Kotlin/Android nommé `kb_sender`,
   utilisable comme dépendance dans tout projet Android (nom de package
   cohérent, par exemple `com.<monorganisation>.kbsender`).

2. **Modèles de données**
   Les modèles Kotlin correspondant à `KnowledgeItemCreate` (corps de la
   requête) et `KnowledgeItemResponse` (réponse du serveur), tels que décrits
   dans `web-service-api.md`, avec les annotations de sérialisation JSON
   adaptées au convertisseur Retrofit choisi.

3. **Interface Retrofit**
   L'interface Retrofit et la configuration du client (base URL, convertisseur,
   etc.).

4. **Classe de test unitaire**
   Une classe de test unitaire (déclenchée **manuellement** par le
   développeur, **sans interface graphique**) qui :
   - construit un exemple de fiche de connaissance dont les champs
     `description`, `code` et `solution` utilisent le formatage Markdown
     (y compris un bloc de code avec balise de langage, par exemple
     ` ```kotlin ... ``` `) ;
   - appelle la fonction d'envoi de la librairie ;
   - vérifie que la réponse est un succès (`HTTP 201`) et que la fiche
     retournée contient un `id` valide ;
   - journalise le résultat (succès avec l'`id` de la fiche créée, ou détail
     de l'erreur) afin que le développeur puisse confirmer visuellement que
     l'enregistrement en base SQLite a bien eu lieu.

5. **Fonction d'envoi**
   Une fonction publique `suspend` qui :
   - prend en paramètres les champs de `KnowledgeItemCreate`
     (`titre`, `theme_name`, `type_name` obligatoires ; `description`, `code`,
     `solution`, `tags` optionnels) ;
   - effectue l'appel `POST /api/knowledge` via Retrofit ;
   - retourne un résultat exploitable indiquant clairement le **succès** (avec
     la fiche créée renvoyée par le serveur, incluant son `id`) ou
     l'**échec** (code HTTP et message d'erreur), sans planter l'application
     appelante.
     
     
6. **Gestion d'erreur** — reste à 2 cas, pas de taxonomie d'erreurs
   Le seul consommateur de cette librairie est la classe de test du point 5,
   qui se contente de distinguer **succès / échec** (`onSuccess { ... }` /
   `onFailure { fail(message) }`, ou un simple `when`) sans jamais brancher
   sur un type d'erreur précis. La gestion d'erreur doit donc rester
   minimale, par exemple :

   ```kotlin
   sealed interface SendResult<out T> {
       data class Success<T>(val data: T) : SendResult<T>
       data class Failure(val message: String, val httpCode: Int? = null) : SendResult<Nothing>
   }
   ```

   - **Pas** d'interface `Error` générique ni d'enum `DataError` avec une
     variante par code HTTP (`UNAUTHORIZED`, `NOT_FOUND`, `PAYLOAD_TOO_LARGE`,
     etc.) : un seul cas `Failure(message, httpCode)` suffit.
   - **N'ajoute aucune fonction utilitaire non utilisée par la classe de
     test** (pas de `map`, `asEmptyResult`, `EmptyResult`, etc.) — uniquement
     ce qui sert réellement à exploiter le résultat (`onSuccess`/`onFailure`
     ou un `when (result)`).
   - Dans la fonction interne qui exécute l'appel (`safeCall` ou équivalent),
     catch les exceptions réseau (`IOException`, `SocketTimeoutException`,
     `UnknownHostException`, `SerializationException`, etc.) **de façon
     générique** et construis un `message` lisible à partir de l'exception —
     pas une variante d'erreur dédiée par type d'exception.
   - Pour les réponses HTTP de `POST /api/knowledge`, ne distingue que les cas
     réellement documentés dans `web-service-api.md` §7 pour cet endpoint :
     `201` (succès), `422` (validation), `5xx` (erreur serveur) ; tout le
     reste tombe dans un `Failure` générique avec le code HTTP et le corps de
     la réponse comme message. Ne crée pas de cas spécifiques pour des codes
     non documentés pour cet endpoint (`401`, `404`, `413`...).

7. **Dépendances Gradle**
   Les dépendances Gradle nécessaires (Retrofit, convertisseur JSON,
   coroutines, framework de test) et comment les déclarer dans le
   `build.gradle.kts` du module.   




## Question complémentaire   
Précise également comment:   
a-installer la librairie dans **mavenLocal**   
b-**référencer ce module `kb_sender` comme dépendance**
depuis un autre projet Android.

---

### 📝 Retour d'expérience : Paramétrage de la librairie `kb_sender`

Voici les points de vigilance identifiés lors de la création de la librairie pour éviter les erreurs de configuration Gradle et réseau :

#### 1. Conflit de version du SDK Android (compileSdk)
  - **Problème** : `androidx.core:core-ktx` en version `1.19.0` (ou supérieure) exige `compileSdk 37`. Le module `kb_sender` doit rester en `compileSdk = 35`, aligné sur le module `app` consommateur (également à `compileSdk 35`)
  — un module consommateur doit avoir un `compileSdk` ≥ celui de la librairie.
  - **Solution** : Conserver une version de `core-ktx` compatible avec `compileSdk 35` (ex. **1.15.0**, déjà utilisée dans le projet). Si une mise à jour future impose `core-ktx ≥ 1.19.0`, relever `compileSdk` à **37** dans **les
  deux modules** (`kb_sender` et `app`) simultanément, jamais dans un seul.

#### 2. Erreur "SoftwareComponent 'release' not found"
- **Problème** : Le plugin `maven-publish` ne trouve pas le composant "release" si celui-ci n'est pas explicitement exposé par le plugin Android.
- **Solution** :
    - Ajouter dans le bloc `android {}` : `publishing { singleVariant("release") { withSourcesJar() } }`.
    - Envelopper la configuration des publications dans un bloc `afterEvaluate { ... }`.

#### 3. Importation du convertisseur Serialization
- **Problème** : Erreur de résolution de symbole pour `asConverterFactory`.
- **Solution** : Depuis Retrofit **2.11.0**, utiliser l'import officiel : `import retrofit2.converter.kotlinx.serialization.asConverterFactory`.

#### 4. Coroutines dans les Tests Unitaires
- **Problème** : `runBlocking` non reconnu dans les tests unitaires.
- **Solution** : Ajouter `testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")` (ou via version catalog) dans le `build.gradle.kts`.

#### 5. URL du Web-Service
- **Problème** : Erreur de connexion au service (`Connection Refused`).
- **Solution** : Pour les tests unitaires (JVM) s'exécutant sur le PC, utiliser impérativement `http://localhost:8002` comme défini dans `web-service-api.md`.

#### 6. Fichiers Proguard manquants
- **Problème** : Échec du build car `consumer-rules.pro` est référencé mais le fichier n'existe pas physiquement.
- **Solution** : Créer un fichier `consumer-rules.pro` (même vide) à la racine du module.
