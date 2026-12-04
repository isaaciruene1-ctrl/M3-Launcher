package com.example.core

sealed interface LauncherResult<out T> {
  data object Loading : LauncherResult<Nothing>
  data class Success<T>(val data: T) : LauncherResult<T>
  data class Error(val message: String, val cause: Throwable? = null) : LauncherResult<Nothing>
}
