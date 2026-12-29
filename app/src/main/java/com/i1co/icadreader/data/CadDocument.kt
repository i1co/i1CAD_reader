package com.i1co.icadreader.data

data class CadDocument(
    val id: Long,
    val displayName: String,
    val localPath: String,
    val extension: String,
    val lastOpenedAt: Long,
    val lastPosition: String
)
