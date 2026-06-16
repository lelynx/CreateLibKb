package com.example.kbsender.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Fiche de connaissance renvoyée par le serveur (cf. web-service-api.md §2.3),
 * notamment en réponse à `POST /api/knowledge` (201 Created).
 */
@Serializable
data class KnowledgeItemResponse(
    val id: Int,
    @SerialName("theme_id") val themeId: Int? = null,
    @SerialName("type_id") val typeId: Int? = null,
    val titre: String,
    val description: String? = null,
    val code: String? = null,
    val solution: String? = null,
    val tags: String? = null,
    @SerialName("date_creation") val dateCreation: String,
    @SerialName("date_modification") val dateModification: String,
    @SerialName("theme_name") val themeName: String? = null,
    @SerialName("theme_icon") val themeIcon: String? = null,
    @SerialName("type_name") val typeName: String? = null,
    @SerialName("type_icon") val typeIcon: String? = null,
)
