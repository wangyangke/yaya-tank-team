package com.spatialgarden.yaya.domain.port

import com.spatialgarden.yaya.domain.model.GardenRecord

/** 测试用内存 fake：记录最近一次存档并统计写入次数，用于幂等 / 恢复断言。 */
class FakeRecordStore(initial: GardenRecord? = null) : RecordStore {
    private var stored: GardenRecord? = initial
    var writes: Int = 0
        private set

    override fun load(): GardenRecord = stored ?: GardenRecord()

    override fun save(record: GardenRecord) {
        stored = record
        writes++
    }
}
