package com.spatialgarden.yaya.domain.model

/**
 * 战绩记录纯 Kotlin 编解码，无 Android / org.json 依赖，可在 JVM 单测。
 * 信封格式：`v=1;wins=<非负整数>;sprouts=<非负整数>;wave=<非负整数>`（wave 1-based）。
 * 容错口径：版本未知 / 字段缺失 / 非数字 / 负值 / 乱码 / 旧格式 → 整体回退 [GardenRecord]，不做逐字段钳制。
 */
object GardenRecordCodec {
    private const val VERSION = "1"

    fun encode(record: GardenRecord): String =
        "v=$VERSION;wins=${record.wins};sprouts=${record.bestSprouts};wave=${record.bestWave}"

    fun decode(raw: String?): GardenRecord {
        if (raw.isNullOrBlank()) return GardenRecord()
        val fields = raw.split(';')
            .mapNotNull { entry ->
                entry.split('=').let { pair -> if (pair.size == 2) pair[0].trim() to pair[1].trim() else null }
            }
            .toMap()
        if (fields["v"] != VERSION) return GardenRecord()
        val wins = fields["wins"]?.toNonNegativeInt() ?: return GardenRecord()
        val sprouts = fields["sprouts"]?.toNonNegativeInt() ?: return GardenRecord()
        val wave = fields["wave"]?.toNonNegativeInt() ?: return GardenRecord()
        return GardenRecord(wins, sprouts, wave)
    }

    private fun String.toNonNegativeInt(): Int? = toIntOrNull()?.takeIf { it >= 0 }
}
