package com.example.kbsender

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Test manuel (JVM, sans UI) : envoie une fiche de connaissance d'exemple au
 * web-service `web-service-kb` (http://localhost:8002) et vérifie que la
 * réponse est un succès HTTP 201 avec un `id` valide.
 *
 * Prérequis : le serveur `web-service-kb` doit être démarré localement
 * (http://localhost:8002) avant d'exécuter ce test.
 *
 * Pour vérifier le fonctionnement de la librairie, exécuter ce test puis
 * consulter la base de données SQLite du web-service : la fiche envoyée doit
 * y être présente.
 */
class KbSenderManualTest {

    @Test
    fun sendKnowledgeItem_returnsCreatedItemWithId() = runBlocking {
        val description = """
            Quand utiliser StateFlow ou SharedFlow dans une architecture MVVM ?

            - **StateFlow** : conserve toujours une valeur, idéal pour représenter un état UI.
            - **SharedFlow** : diffuse des événements one-shot, sans valeur initiale requise.
        """.trimIndent()

        val code = """
            ```kotlin
            // StateFlow : état UI (valeur initiale requise)
            val uiState = MutableStateFlow(UiState.Loading)

            // SharedFlow : événements one-shot
            val events = MutableSharedFlow<UiEvent>()
            ```
        """.trimIndent()

        val solution = "Utiliser StateFlow pour l'état persistant, SharedFlow pour les événements consommés une seule fois."

        val result = KbSender.sendKnowledgeItem(
            titre = "Kotlin — StateFlow vs SharedFlow",
            themeName = "Kotlin",
            typeName = "Concept",
            description = description,
            code = code,
            solution = solution,
            tags = "kotlin, flow, coroutines, mvvm",
        )

        when (result) {
            is SendResult.Success -> {
                val fiche = result.data
                println("Fiche créée avec succès : id=${fiche.id}, titre=\"${fiche.titre}\"")
                assertTrue("L'id retourné doit être positif", fiche.id > 0)
            }
            is SendResult.Failure -> {
                println("Échec de l'envoi : httpCode=${result.httpCode}, message=${result.message}")
                fail("Échec de l'envoi de la fiche : ${result.message} (HTTP ${result.httpCode})")
            }
        }
    }
}
