package com.spark.app.domain.model

data class Chapter(
    val index: Int,
    val title: String,
)

data class Book(
    val id: String,
    val name: String,
    val colorKey: String,
    val chapters: List<Chapter> = emptyList(),
)
