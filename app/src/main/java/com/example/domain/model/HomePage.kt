package com.example.domain.model

data class HomePage(
  val index: Int,
  val items: List<HomeItem> = emptyList(),
)

data class HomeLayout(
  val pages: List<HomePage> = listOf(HomePage(index = 0)),
  val dockItems: List<HomeItem> = emptyList(),
  val schemaVersion: Int = 1,
)
