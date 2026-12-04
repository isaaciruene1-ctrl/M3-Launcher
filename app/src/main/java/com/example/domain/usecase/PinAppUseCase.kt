package com.example.domain.usecase

import com.example.domain.model.AppInfo
import com.example.domain.repository.HomeRepository

class PinAppUseCase(
  private val homeRepository: HomeRepository,
) {
  suspend operator fun invoke(
    app: AppInfo,
    targetPage: Int,
    gridColumns: Int,
    gridRows: Int,
    toDock: Boolean = false,
  ): Result<Unit> =
    homeRepository.pinAppToHome(
      app = app,
      targetPage = targetPage,
      gridColumns = gridColumns,
      gridRows = gridRows,
      toDock = toDock,
    )
}
