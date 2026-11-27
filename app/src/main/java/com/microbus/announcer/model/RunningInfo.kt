package com.microbus.announcer.model

import java.time.LocalTime

// 路线类型
enum class LineSourceType {
    LOCAL,
    CLOUD
}

class RunningInfo(
    var time: LocalTime,

    var lineId: Int,
    var stationId: Int,

    var cloudLineId: String = "",
    var cloudStationId: String = "",

    var lineName: String,
    var terminalName: String,
    var stationName: String,
    var stationState: Int
)