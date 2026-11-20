package com.microbus.announcer.bean

import java.io.Serializable

data class Line(
    var id: Int? = null,
    var name: String = "",

    var upLineStation: String = "",
    var downLineStation: String = "",

    var upCloudLineStation: String = "",    //自 dbVersion 3 起
    var downCloudLineStation: String = "",  //自 dbVersion 3 起
    var cloudId: String = "",  //双向路线用空格分开（upCloudId downCloudId），自 dbVersion 4 起

    @Deprecated("use isRingRoute instead")
    var isUpAndDownInvert: Boolean = true,
    var type: String = "B",
    var isRingRoute: Boolean = false, //自 dbVersion 2 起
) : Serializable