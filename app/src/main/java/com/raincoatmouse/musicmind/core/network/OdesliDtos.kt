package com.raincoatmouse.musicmind.core.network

import kotlinx.serialization.Serializable

@Serializable
data class OdesliResponse(
    val pageUrl: String? = null,
    val linksByPlatform: Map<String, OdesliPlatformLink> = emptyMap(),
)

@Serializable
data class OdesliPlatformLink(
    val url: String,
    val entityUniqueId: String? = null,
)
