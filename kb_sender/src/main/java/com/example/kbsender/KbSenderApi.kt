package com.example.kbsender

import com.example.kbsender.model.KnowledgeItemCreate
import com.example.kbsender.model.KnowledgeItemResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * Unique endpoint exposé par cette librairie (cf. web-service-api.md §6).
 */
internal interface KbSenderApi {

    @Headers("Content-Type: application/json")
    @POST("api/knowledge")
    suspend fun createKnowledgeItem(@Body item: KnowledgeItemCreate): Response<KnowledgeItemResponse>
}
