package com.example.kbsender

import com.example.kbsender.model.KnowledgeItemCreate
import com.example.kbsender.model.KnowledgeItemResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Point d'entrée public de la librairie `kb_sender`.
 *
 * Envoie une fiche de connaissance au web-service `web-service-kb` via
 * `POST /api/knowledge` (cf. web-service-api.md).
 */
object KbSender {

    private const val BASE_URL = "http://localhost:8002/"

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val api: KbSenderApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(KbSenderApi::class.java)
    }

    /**
     * Envoie une fiche de connaissance au serveur.
     *
     * [description], [code] et [solution] sont des chaînes brutes pouvant
     * contenir du Markdown (y compris des blocs de code avec balise de
     * langage) : elles sont transmises sans altération.
     */
    suspend fun sendKnowledgeItem(
        titre: String,
        themeName: String,
        typeName: String,
        description: String? = null,
        code: String? = null,
        solution: String? = null,
        tags: String? = null,
    ): SendResult<KnowledgeItemResponse> = safeCall {
        api.createKnowledgeItem(
            KnowledgeItemCreate(
                titre = titre,
                themeName = themeName,
                typeName = typeName,
                description = description,
                code = code,
                solution = solution,
                tags = tags,
            )
        )
    }

    private suspend fun safeCall(
        call: suspend () -> Response<KnowledgeItemResponse>
    ): SendResult<KnowledgeItemResponse> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                SendResult.Success(body)
            } else {
                val message = response.errorBody()?.string()
                    ?: "Réponse HTTP ${response.code()} sans corps"
                SendResult.Failure(message, response.code())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SendResult.Failure(e.message ?: e.toString())
        }
    }
}
