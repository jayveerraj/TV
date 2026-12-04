package com.jayveerraj.tv.domain

val LANGUAGES = listOf("Gujarati", "Hindi", "English")

/** Sent to stream servers that don't ask for a specific browser. */
const val DEFAULT_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0 Mobile Safari/537.36"

data class Channel(
    val id: String,
    val name: String,
    val language: String,
    val category: String,
    val official: Boolean,
    val streamUrl: String,
    val backupUrl: String? = null,
    /** Logo file inside composeResources/files, e.g. "logos/ddnews.in_sd.webp". Never a web address. */
    val logoPath: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
) {
    val subtitle: String get() = "$language · $category"
    val streamUrls: List<String> get() = listOfNotNull(streamUrl, backupUrl)
}
