# `kb_sender` — Guide d'utilisation

## But de la librairie

`kb_sender` est une petite librairie Kotlin/Android dont **l'unique rôle** est
d'envoyer une **fiche de connaissance** au web-service `web-service-kb`
(API documentée dans `web-service-api.md`), afin qu'il l'enregistre dans sa
base de données SQLite.

Elle n'appelle **qu'un seul endpoint** : `POST /api/knowledge`.
Elle n'expose aucun autre endpoint (pas de lecture, mise à jour, suppression,
thèmes, types, tags...).

### Cas d'usage prévu

1. Un développeur demande à une IA de générer une fiche de connaissance
   (titre, thème, type, description, code, solution, tags).
2. L'IA écrit une **classe de test unitaire JVM** (sans interface graphique)
   qui appelle `KbSender.sendKnowledgeItem(...)` avec cette fiche.
3. Le développeur exécute ce test **manuellement** depuis Android Studio.
4. Le test journalise le résultat :
   - **succès** → `id` de la fiche créée (log + assertion `id > 0`) ;
   - **échec** → message d'erreur + code HTTP, et le test échoue
     (`fail(...)`).
5. Le développeur vérifie dans la base SQLite du web-service que la fiche est
   bien présente.

---

## Prérequis

- Le serveur `web-service-kb` doit être démarré et accessible sur
  `http://localhost:8002` (base URL câblée dans la librairie, cf.
  `web-service-api.md` §1). Les tests sont exécutés en JVM sur le PC, donc
  `localhost` pointe vers la machine qui lance Gradle/Android Studio.
- Le module consommateur doit avoir `compileSdk >= 35`.

---

## Ajouter la dépendance dans un projet Android

### 1. Publier la librairie dans mavenLocal (une fois, depuis le repo `kb_sender`)

```bash
./gradlew :kb_sender:publishToMavenLocal
```

Cela publie `com.example.kbsender:kb_sender:1.0.0`.

### 2. Déclarer le repository `mavenLocal()` côté projet consommateur

`settings.gradle.kts` :

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal() // requis pour kb_sender
    }
}
```

### 3. Ajouter la dépendance dans le module `app`

`app/build.gradle.kts` :

```kotlin
dependencies {
    implementation("com.example.kbsender:kb_sender:1.0.0")
}
```

---

## API publique

Tout se trouve dans le package **`com.example.kbsender`**.

### Fonction d'envoi

```kotlin
object KbSender {
    suspend fun sendKnowledgeItem(
        titre: String,
        themeName: String,
        typeName: String,
        description: String? = null,
        code: String? = null,
        solution: String? = null,
        tags: String? = null,
    ): SendResult<KnowledgeItemResponse>
}
```

- `titre`, `themeName`, `typeName` : **obligatoires**.
- `description`, `code`, `solution`, `tags` : optionnels (`null` si absents).
- C'est une fonction **`suspend`** : à appeler depuis une coroutine (ex.
  `runBlocking { ... }` dans un test JVM).
- `themeName` / `typeName` n'ont **pas besoin d'exister au préalable** côté
  serveur : le service les crée automatiquement si besoin
  (`get_or_create`, cf. `web-service-api.md` §8).

### Résultat — `SendResult<T>`

```kotlin
sealed interface SendResult<out T> {
    data class Success<T>(val data: T) : SendResult<T>
    data class Failure(val message: String, val httpCode: Int? = null) : SendResult<Nothing>
}
```

- `Success(data)` → `data` est un `KnowledgeItemResponse` (la fiche créée,
  avec son `id`). Correspond à `HTTP 201`.
- `Failure(message, httpCode)` → cas générique unique pour tout le reste
  (`422` validation, `5xx` erreur serveur, erreurs réseau type
  `IOException`/`SocketTimeoutException`/`UnknownHostException`, erreurs de
  sérialisation...). `message` est lisible (corps de la réponse HTTP ou
  message de l'exception), `httpCode` est `null` pour les erreurs réseau/
  sérialisation.

À consommer avec un simple `when` :

```kotlin
when (val result = KbSender.sendKnowledgeItem(/* ... */)) {
    is SendResult.Success -> { /* result.data.id, ... */ }
    is SendResult.Failure -> { /* result.message, result.httpCode */ }
}
```

### `KnowledgeItemResponse` (champs accessibles sur `result.data`)

| Champ               | Type    | Description                      |
|---------------------|---------|-----------------------------------|
| `id`                | Int     | Identifiant de la fiche créée     |
| `themeId`           | Int?    | FK thème                          |
| `typeId`            | Int?    | FK type                           |
| `titre`             | String  | Titre de la fiche                 |
| `description`       | String? | Description (Markdown)            |
| `code`              | String? | Code (Markdown, bloc de code)     |
| `solution`          | String? | Solution (Markdown)                |
| `tags`              | String? | Tags séparés par des virgules     |
| `dateCreation`      | String  | Date ISO 8601                     |
| `dateModification`  | String  | Date ISO 8601                     |
| `themeName`         | String? | Nom du thème                      |
| `themeIcon`         | String? | Icône du thème                    |
| `typeName`          | String? | Nom du type                       |
| `typeIcon`          | String? | Icône du type                     |

---

## Formatage Markdown des champs `description`, `code`, `solution`

Ces champs sont de simples `String?` transmis **tels quels** au serveur
(aucun échappement particulier requis au-delà de l'échappement JSON standard
fait par kotlinx.serialization).

- Utiliser `\n` pour les retours à la ligne (ou des chaînes Kotlin multi-
  lignes avec `"""..."""` + `.trimIndent()`).
- Le champ `code` doit de préférence inclure un bloc avec balise de langage :

  ````
  ```kotlin
  val state = MutableStateFlow(0)
  ```
  ````

- `description` et `solution` supportent titres, listes, gras, etc.

---

## Exemple complet — classe de test unitaire (à générer par l'IA)

```kotlin
package com.example.createkblib

import com.example.kbsender.KbSender
import com.example.kbsender.SendResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EnvoyerFicheConnaissanceTest {

    @Test
    fun envoyerFiche() = runBlocking {
        val description = """
            Contexte ou problème décrit ici.

            - Point A
            - Point B
        """.trimIndent()

        val code = """
            ```kotlin
            fun hello() = println("Hello!")
            ```
        """.trimIndent()

        val solution = "Explication de la solution, en **Markdown**."

        val result = KbSender.sendKnowledgeItem(
            titre = "Une fiche de test",
            themeName = "Kotlin",
            typeName = "Snippet",
            description = description,
            code = code,
            solution = solution,
            tags = "kotlin, exemple",
        )

        when (result) {
            is SendResult.Success -> {
                println("Fiche créée avec succès : id=${result.data.id}")
                assertTrue("L'id retourné doit être positif", result.data.id > 0)
            }
            is SendResult.Failure -> {
                println("Échec : httpCode=${result.httpCode}, message=${result.message}")
                fail("Échec de l'envoi : ${result.message} (HTTP ${result.httpCode})")
            }
        }
    }
}
```

Le développeur exécute ce test manuellement depuis Android Studio
(clic droit sur le fichier → *Run*), avec `web-service-kb` démarré en local,
puis vérifie la présence de la fiche dans la base SQLite du service.

---

## Dépannage — conflit `androidx.core` / `compileSdk` dans le projet consommateur

`kb_sender` ne dépend pas de `androidx.core` / `androidx.core-ktx`. Si
l'ajout de la dépendance `kb_sender` fait apparaître une erreur du type :

```
Dependency 'androidx.core:core-ktx:1.19.0' requires libraries and applications
that depend on it to compile against version 37 or later of the Android APIs.
:app is currently compiled against android-36.x.
```

➡️ Ce n'est **pas un problème de `kb_sender`** : c'est un conflit propre au
projet consommateur entre sa version de `androidx.core`/`core-ktx`
(`1.19.0`, qui exige `compileSdk 37`) et son `compileSdk` actuel (`36` ou
moins). L'ajout de `kb_sender` déclenche simplement une vérification AAR
metadata qui révèle ce conflit préexistant.

Deux solutions, au choix, **dans le projet consommateur** (pas dans
`kb_sender`) :

1. **Rétrograder `core` / `core-ktx`** vers une version compatible avec le
   `compileSdk` actuel, par exemple `1.15.0` :

   ```toml
   # gradle/libs.versions.toml
   [versions]
   coreKtx = "1.15.0"
   ```

2. **Ou monter `compileSdk` à 37** dans le module `app` consommateur :

   ```kotlin
   android {
       compileSdk = 37
   }
   ```

   `kb_sender` reste à `compileSdk = 35`, ce qui est compatible : un
   consommateur doit juste avoir `compileSdk >= compileSdk de la librairie`.
