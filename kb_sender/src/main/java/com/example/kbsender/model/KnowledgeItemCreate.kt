package com.example.kbsender.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Corps de la requête `POST /api/knowledge` (cf. web-service-api.md §2.4).
 *
 * [description], [code] et [solution] acceptent du contenu Markdown brut
 * (titres, listes, blocs de code avec balise de langage, `\n`...) et sont
 * transmis tels quels dans le JSON, sans transformation.
 */
@Serializable
data class KnowledgeItemCreate(
    val titre: String,
    @SerialName("theme_name") val themeName: String,
    @SerialName("type_name") val typeName: String,
    val description: String? = null,
    val code: String? = null,
    val solution: String? = null,
    val tags: String? = null,
)
