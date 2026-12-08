package com.spatialgarden.yaya.data.repository

import android.content.Context
import androidx.core.content.edit
import com.spatialgarden.yaya.domain.model.GardenRecord
import com.spatialgarden.yaya.domain.model.GardenRecordCodec
import com.spatialgarden.yaya.domain.port.RecordStore

/**
 * SharedPreferences 薄封装。业务规则与容错编解码都在纯 Kotlin 层；本类只负责取值 / 存值串。
 * 真机 / 模拟器的真实写入、跨进程存活与卸载清理本机无 Android 运行时，不在 JVM 证据内。
 */
class PrefsRecordStore(context: Context) : RecordStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): GardenRecord = GardenRecordCodec.decode(prefs.getString(KEY_RECORD, null))

    override fun save(record: GardenRecord) {
        prefs.edit { putString(KEY_RECORD, GardenRecordCodec.encode(record)) }
    }

    private companion object {
        const val PREFS_NAME = "garden_record"
        const val KEY_RECORD = "garden_record"
    }
}
