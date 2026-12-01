package com.spatialgarden.yaya.ui.garden

import android.content.res.AssetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.spatialgarden.yaya.data.repository.AssetGardenRepository
import com.spatialgarden.yaya.data.repository.GardenRepository
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase

class GardenViewModelFactory(private val repository: GardenRepository) : ViewModelProvider.Factory {
    constructor(assets: AssetManager) : this(AssetGardenRepository(assets))

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == GardenViewModel::class.java)
        val config = repository.load()
        @Suppress("UNCHECKED_CAST")
        return GardenViewModel(config, GardenRulesUseCase(config.rules)) as T
    }
}
