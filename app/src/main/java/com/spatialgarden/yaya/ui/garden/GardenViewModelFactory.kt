package com.spatialgarden.yaya.ui.garden

import android.content.Context
import com.spatialgarden.yaya.data.repository.AssetGardenRepository
import com.spatialgarden.yaya.data.repository.GardenRepository
import com.spatialgarden.yaya.data.repository.PrefsRecordStore
import com.spatialgarden.yaya.domain.port.RecordStore
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class GardenViewModelFactory(
    private val repository: GardenRepository,
    private val recordStore: RecordStore? = null,
) : ViewModelProvider.Factory {
    constructor(context: Context) : this(AssetGardenRepository(context.assets), PrefsRecordStore(context))

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == GardenViewModel::class.java)
        val config = repository.load()
        @Suppress("UNCHECKED_CAST")
        return GardenViewModel(config, GardenRulesUseCase(config.rules), recordStore) as T
    }
}
