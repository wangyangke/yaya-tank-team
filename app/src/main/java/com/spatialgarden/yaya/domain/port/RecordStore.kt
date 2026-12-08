package com.spatialgarden.yaya.domain.port

import com.spatialgarden.yaya.domain.model.GardenRecord

/**
 * 跨局战绩持久化端口。纯领域接口，无 Android 依赖；平台层提供薄封装实现。
 * 只落 record 三字段（wins / bestSprouts / bestWave），不落局内状态 / 设置。
 */
interface RecordStore {
    fun load(): GardenRecord
    fun save(record: GardenRecord)
}
