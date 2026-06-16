package com.example.kbsender

/**
 * Résultat de l'envoi d'une fiche de connaissance au web-service.
 *
 * Volontairement minimal : un seul cas de succès et un seul cas d'échec
 * générique (message + code HTTP optionnel), sans taxonomie d'erreurs.
 */
sealed interface SendResult<out T> {
    data class Success<T>(val data: T) : SendResult<T>
    data class Failure(val message: String, val httpCode: Int? = null) : SendResult<Nothing>
}
