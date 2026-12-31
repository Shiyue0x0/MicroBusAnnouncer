package com.microbus.announcer.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.UiModeManager
import android.app.UiModeManager.MODE_NIGHT_YES
import android.content.Context
import android.content.Context.UI_MODE_SERVICE
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Environment
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.maps.model.LatLng
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.microbus.announcer.model.EsItem
import com.microbus.announcer.bean.Line
import com.microbus.announcer.bean.Station
import com.microbus.announcer.database.LineDatabaseHelper
import com.microbus.announcer.database.StationDatabaseHelper
import com.microbus.announcer.databinding.DialogLineInfoBinding
import com.microbus.announcer.databinding.DialogStationInfoBinding
import java.io.BufferedReader
import java.io.File
import java.io.FileWriter
import java.io.InputStreamReader
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import com.microbus.announcer.activity.WebviewActivity
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AlertDialog
import com.amap.api.maps.AMap
import com.amap.api.maps.AMap.MAP_TYPE_NIGHT
import com.amap.api.maps.AMap.MAP_TYPE_NORMAL
import com.amap.api.services.busline.BusLineItem
import com.amap.api.services.busline.BusLineResult
import com.microbus.announcer.service.PermissionManager
import com.microbus.announcer.R
import com.microbus.announcer.service.TranslationService
import com.microbus.announcer.service.CloudStationCache
import com.microbus.announcer.model.StationStatus
import com.microbus.announcer.service.LinePathAndStationPointService
import com.microbus.announcer.ui.font.GalanoGrotesqueBold
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import kotlin.text.iterator
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.appcompat.content.res.AppCompatResources

class Utils(private val context: Context) {

    var tag: String = javaClass.simpleName
    private var prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    val appRootPath =
        Environment.getExternalStorageDirectory().absolutePath + "/Announcer"

    val baseActionName = "com.microbus.announcer"

    val tryListeningAnActionName = "${baseActionName}.try_listening_an"
    val switchLineActionName = "${baseActionName}.switch_line"

    val editLineOnMapActionName = "${baseActionName}.edit_line_on_map"

    val requestCityFromLocationActionName = "${baseActionName}.request_city_from_location"

    val sendCityFromLocationActionName = "${baseActionName}.send_city_from_location"

    val openLocationActionName = "${baseActionName}.open_location"

    val setLoudnessBoostAmountName = "${baseActionName}.set_loudness_boost_amount"

    val backHomeName = "${baseActionName}.back_home"

    val pauseAnnounceName = "${baseActionName}.pause_announce"

    val preloadingCommonTextName = "${baseActionName}.preloading_common_text"

    val preloadingStationName = "${baseActionName}.preloading_station"

    val ON_PLAYER_STATE_READY = "${baseActionName}.PLAYER_STATE_READY"

    val ON_PLAYER_STATE_ENDED = "${baseActionName}.PLAYER_STATE_ENDED"

    val ON_PLAYER_STOP = "${baseActionName}.PLAYER_STOP"

    val ON_LINE_CHANGED = "${baseActionName}.LINE_CHANGED"


    val LOAD_LOCAL_LINE = 0
    val LOAD_LINE_ALL = 1
    val LOAD_CLOUD_LINE = 2
    val SET_TEMPORARY_LINE_NAME = 3

    lateinit var toast: Toast

    /**
     * Toast提示
     * @param msg 提示内容
     * @param isCannelLast 是否取消之前的Toast，立即显示当前的Toast
     */
    fun showMsg(msg: String, isCannelLast: Boolean = false) {

        if (isCannelLast && ::toast.isInitialized)
            toast.cancel()

        toast = Toast.makeText(context, msg, Toast.LENGTH_LONG)
        toast.show()

    }


    /**
     * 用Haversine公式计算两点间距离（米）
     * @param lon1 起点经度
     * @param lat1 起点纬度
     * @param lon2 终点经度
     * @param lat2 终点纬度
     */
    fun calculateDistance(
        lon1: Double,
        lat1: Double,
        lon2: Double,
        lat2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(
            Math.toRadians(
                lat2
            )
        ) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return 6371 * 1000 * c
    }


//    /**
//     * 从设置中获取默认路线名称
//     */
//    fun getDefaultLineName(): String {
//        return prefs.getString("defaultLineName", "")!!
//    }

    /**
     * 从设置中获取是否显示底部导航栏
     */
    fun getIsShowBottomBar(): Boolean {
        return prefs.getBoolean("showBottomBar", true)
    }


    /**
     * 从设置中获取是否显示底部导航栏
     */
    fun getIsLiquidGlass(): Boolean {
        return prefs.getBoolean("liquidGlass", true)
    }

    /**
     * 从设置中获取是否退出后保留后台
     */
    fun getIsSaveBackAfterExit(): Boolean {
        return prefs.getBoolean("saveBackAfterExit", false)
    }


    /**
     * 从设置中获取是否发送运行通知
     */
    fun getNotice(): Boolean {
        return prefs.getBoolean("notice", true)
    }

    /**
     * 从设置中获取站点列表是否显示该站点的线路名
     */
    fun getIsShowStationLineNames(): Boolean {
        return prefs.getBoolean("showStationLineNames", true)
    }

    fun setShowStationLineNames(show: Boolean) {
        prefs.edit { putBoolean("showStationLineNames", show) }
    }

    /**
     * 从设置中获取是否启用左侧电显
     */
    fun getIsOpenLeftEs(): Boolean {
        return prefs.getBoolean("isOpenLeftEs", true)
    }

    /**
     * 从设置中获取是否启用中部电显
     */
    fun getIsOpenMidEs(): Boolean {
        return prefs.getBoolean("isOpenMidEs", true)
    }

    /**
     * 从设置中获取是否启用巡航模式
     */
    fun getIsNavMode(): Boolean {
        return prefs.getBoolean("isNavMode", true)
    }

    /**
     * 从设置中获取全站路线是否显示该类型站点
     * @param type 路线类型：C社区|B公交|U地铁|T火车
     */
    fun getLineAllStationTypeEnable(type: String): Boolean {
        return prefs.getBoolean("LineAllStationType${type}Enable", true)
    }

    /**
     * 从设置中获取界面语言
     * @return zh中文，en英文
     */
    fun getUILang(): String {
        val prefStr = prefs.getString("lang", "auto")
        return if (prefStr == "auto")
            Locale.getDefault().language
        else
            prefStr!!
    }

    fun getEnableAppDpi(): Boolean {
        return prefs.getBoolean("enableAppDpi", false)
    }

    fun setEnableAppDpi(enable: Boolean) {
        prefs.edit { putBoolean("enableAppDpi", enable) }
    }

    // -1表示使用默认DPI
    fun getAppDpi(): Int {
        return prefs.getInt("appDpi", 400)
    }

    @SuppressLint("UseKtx")
    fun setAppDpi(dpi: Int) {
        prefs.edit { putInt("appDpi", dpi).commit() }
    }

    /**
     * 从设置中获取所在城市
     */
    fun getCity(): String {
        return prefs.getString("city", "桂林市") ?: "桂林市"
    }

    fun setUILang(lang: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
    }

    /**
     * 从设置中获取点击地图是否复制经纬度
     */
    fun getIsClickMapToCopyLngLat(): Boolean {
        return prefs.getBoolean("clickMapToCopyLngLat", true)
    }

    /**
     * 从设置中获取点击地图是否复制经纬度
     */
    fun getIsClickMapToAddStation(): Boolean {
        return prefs.getBoolean("clickMapToAddStation", false)
    }

    /**
     * 从设置中获取是否通过点击兴趣点添加站点
     */
    fun getIsClickPOIToAddStation(): Boolean {
        return prefs.getBoolean("clickPOIToAddStation", false)
    }

    /**
     * 从设置中获取点击定位按钮是否复制经纬度
     */
    fun getIsClickLocationButtonToCopyLngLat(): Boolean {
        return prefs.getBoolean("clickLocationButtonToCopyLngLat", false)
    }

    /**
     * 从设置中获取是否启用路线规划
     */
    fun getIsLinePlanning(): Boolean {
        return prefs.getBoolean("linePlanning", true)
    }


    /**
     * 从设置中获取是否启用地图规划路线模式
     */
    fun getIsMapEditLineMode(): Boolean {
        return prefs.getBoolean("mapEditLineMode", false)
    }


    /**
     * 从设置中获取是否自动切换路线方向
     */
    fun getIsAutoSwitchLineDirection(): Boolean {
        return prefs.getBoolean("autoSwitchLineDirection", true)
    }

    /**
     * 从设置中获取站点判定距离
     */
    @Deprecated("请使用getStationRangeByLineType()替代")
    fun getArriveStationDistance(): Double {
        return prefs.getString("arriveStationDistance", "30.0")!!.toDouble()
    }

    /**
     * 根据路线类型获取进站范围半径
     * @param type 路线类型：C社区|B公交|U地铁|T火车
     * @param action 动作： WillIn | In | Out
     */
    fun getStationRangeByLineType(
        type: String,
        action: String,
        useDefault: Boolean = false
    ): Float {
        var default = when (type) {
            "C" -> 20F
            "B" -> 30F
            "U" -> 300F
            "T" -> 500F
            else -> 30F
        }
        when (action) {
//            "WillIn" -> default *= 2.4F
//            "In" -> default *= 1.0F
//            "Out" -> default *= 3.0F
            "WillIn" -> default *= 4.0F
            "In" -> default *= 3.0F
            "Out" -> default *= 1.0F
        }

        if (useDefault) {
            return default
        }

        return prefs.getFloat("${type}Line${action}StationRange", default)
    }

    /**
     * 根据 路线类型 和 动作 设置进站范围半径
     * @param type 路线类型：C社区|B公交|U地铁|T火车
     * @param range 半径
     * @param action 动作： WillIn | In | Out
     */
    fun setStationRangeByLineType(type: String, range: Float, action: String) {
        prefs.edit {
            putFloat("${type}Line${action}StationRange", range)
        }
    }

    /**
     * 从设置中获取是否根据定位自动切换站点状态
     */
    fun getAutoSwitchStationState(action: String): Boolean {
        return prefs.getBoolean("autoSwitchStationStateWhen${action}", true)
    }

    /**
     * 设置是否根据定位自动切换站点状态
     */
    fun setAutoSwitchStationState(action: String, value: Boolean) {
        prefs.edit {
            putBoolean("autoSwitchStationStateWhen${action}", value)
        }
    }

    /**
     * 从设置中获取定位间隔（毫秒）
     */
    fun getLocationInterval(): Int {
        return prefs.getInt("locationInterval", 2500)
    }

    /**
     * 从设置中获取是否当上行从终点站出站时切换反向
     */
    fun getSwitchDirectionWhenOutFromTerminalWithOnUp(): Boolean {
        return prefs.getBoolean("switchDirectionWhenOutFromTerminalWithOnUp", true)
    }


//    /**
//     * 从设置中获取超过秒数自动跟随定位
//     */
//    fun getAutoFollowNavigationWhenAboveSecond(): Long {
//        return prefs.getString("autoFollowNavigationWhenAboveSecond", "10")?.toLong() ?: 10L
//    }

    /**
     * 从设置中获取地图模式
     */
    fun getMapType(): Int {
        return prefs.getString("mapType", "0")?.toInt() ?: 0
    }

    /**
     * 从设置中获取是否启用线路轨迹纠偏
     */
    fun getIsLineTrajectoryCorrection(): Boolean {
        return prefs.getBoolean("lineTrajectoryCorrection", true)
    }

    /**
     * 从设置中获取地图是否显示路况
     */
    fun getIsMapTrafficEnabled(): Boolean {
        return prefs.getBoolean("isMapTrafficEnabled", false)
    }

    fun getEnableHTTPGetVoiceItem(): Boolean {
        return prefs.getBoolean("enableHTTPGetVoiceItem", true)
    }

    /**
     * 从设置中获取是否使用TTS
     */
    fun getIsUseTTS(): Boolean {
        return prefs.getBoolean("useTTS", true)
    }

    fun getHTTPGetVoiceURL(): String {
        return prefs.getString("httpGetVoiceURL", "") ?: ""
    }

    fun getHTTPGetVoiceURLSet(): Set<String> {
        return prefs.getStringSet("httpGetVoiceURLSet", emptySet()) ?: emptySet()
    }

    fun getIsStationChangeVibrator(): Boolean {
        return prefs.getBoolean("stationChangeVibrator", true)
    }

    fun getAnSubtitle(): Boolean {
        return prefs.getBoolean("anSubtitle", true)
    }

    fun getClickMapPauseAn(): Boolean {
        return prefs.getBoolean("clickMapPauseAn", false)
    }

    fun getServiceLanguageStr(): String {
        val default = "请问还有乘客要下车吗？关门了，请注意。关门了。"
        return prefs.getString("serviceLanguageStr", default) ?: default
    }


    fun getAutoAnInterval(): Int {
        return prefs.getInt("autoAnInterval", 0)
    }

    fun getLoudnessBoostAmount(): Int {
        return prefs.getInt("loudnessBoostAmount", 0)
    }

    /**
     * 从设置中获取播报语音库名称
     */
    fun getAnnouncementLibrary(): String {

        val default = "Default"
        if (!isGrantManageFilesAccessPermission()) {
            return default
        }

        return prefs.getString("announcementLibrary", default) ?: default
    }

    /**
     * 从设置中获取是否启用在线翻译
     */
    fun getIsEnableOnlineTranslation(): Boolean {
        return prefs.getBoolean("enableOnlineTranslation", false)
    }

    /**
     * 从设置中获取在线翻译请求语言代码
     */
    fun getOnlineTranslationRequestCode(): String {
        val default = """myMemoryAPI
GET https://api.mymemory.translated.net/get?q={{text}}&langpair=zh-CN|en""".trimIndent()
        return prefs.getString("onlineTranslationRequestCode", default) ?: default
    }

    /**
     * 从设置中获取在线翻译请求返回的结果JSONPath
     * 例如：responseData.translatedText
     */
    fun getOnlineTranslationResponseJSONPath(): String {
        val default = "responseData.translatedText"
        return prefs.getString("onlineTranslationResponseJSONPath", default) ?: default
    }

    /**
     * 从设置中获取是否启用在线导航
     */
    fun getIsEnableOnlineNavigation(): Boolean {
        return prefs.getBoolean("enableOnlineNavigation", false)
    }

    /**
     * 从设置中设置是否启用在线导航
     */
    fun setIsEnableOnlineNavigation(value: Boolean) {
        prefs.edit {
            putBoolean("enableOnlineNavigation", value)
        }
    }

    /**
     * 振动
     */
    fun haptic(view: View?) {
        view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /**
     * 长振动
     */
    fun longHaptic() {

        val vibrator = context.getSystemService(Vibrator::class.java)

        val timings: LongArray = longArrayOf(100, 100, 100, 100, 100)
        val amplitudes: IntArray = intArrayOf(255, 192, 129, 66, 0)
        val repeatIndex = -1

        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, repeatIndex))
    }

    val chineseNumberMap = mapOf(
        "0" to "零", "1" to "一", "2" to "二", "3" to "三", "4" to "四",
        "5" to "五", "6" to "六", "7" to "七", "8" to "八", "9" to "九",
        "10" to "十", "100" to "百", "1000" to "千"
    )

    /**
     * 将3位及以下整数转换为中文读法字符串列表
     * 输入 0,1,...,10,为[0],[1],...,[10]；20,30...,90为[20],[30],...,[90]；其他例如21为[20,1]
     * @param str 要转换的2位及以下整数
     * @param before 列表中每项需要添加的后缀
     * @param isAddZeros 个位数是否补零。如输入1为[0, 1]
     */
    fun intOrLetterToCnReading(
        str: String,
        before: String = "",
        isAddZeros: Boolean = false
    ): ArrayList<String> {
        var list = ArrayList<String>()
        // 英文
        if ("[a-zA-z]+".toRegex().matches(str)) {
            list.add(list.size, "$before$str")
        }
        // 数字
        else if ("[0-9]+".toRegex().matches(str)) {
            Log.d(tag, str)
            val num = str.toInt()

            if (num !in 0..999) {
                return list
            }

            if (num in 100..999) {
                //百位
                list.add(list.size, "$before${num / 100}")
                // 百
                list.add(list.size, "${before}100")
                //一
                if (num % 100 in 10..19) {
                    list.add(list.size, "${before}1")
                }
                // 十位及个位
                if (num != 100)
                    list.addAll(intOrLetterToCnReading((num % 100).toString(), "/cn/number/", true))
            } else if (num in 11..99) {
                // 十位
                if (num >= 20) {
                    list.add(list.size, "$before${num / 10}")
                }
                // 十
                list.add(list.size, "${before}10")
                // 个位
                if (num % 10 != 0) {
                    list.addAll(intOrLetterToCnReading((num % 10).toString(), "/cn/number/", false))
                }
            } else {
                // 零(0-9)
                if (isAddZeros && num != 10)
                    list.add(list.size, "${before}0")
                list.add(list.size, "$before$num")
            }
        }

//        Log.d("L337", "$list")

        list = list.map { numberWithPath ->
            val path = numberWithPath.substringBeforeLast("/")
            val number = numberWithPath.substringAfterLast("/")
            val chineseNumber = chineseNumberMap[number]
            if (chineseNumber != null) "$path/$chineseNumber" else "$path/$number"
        }.toCollection(ArrayList())

//        Log.d("L337", "$list")

        return list
    }

    fun showStationDialog(
        activity: Activity,
        type: String,
        oldStation: Station = Station(null, "MicroBus 欢迎您", "MicroBus", 0.0, 0.0),
        latLng: LatLng = LatLng(0.0, 0.0),
        isOrderLatLng: Boolean = false,
        onAddDone: () -> Unit = {},
        onDelDone: () -> Unit = {},
        name: String = ""
    ) {

        val stationDatabaseHelper = StationDatabaseHelper.getInstance(context)

        val binding =
            DialogStationInfoBinding.inflate(LayoutInflater.from(context))

        val alertDialog =
            MaterialAlertDialogBuilder(context, R.style.CustomAlertDialogStyle)
                .setView(binding.root)
                .setNeutralButton("删除", null)
                .setNegativeButton(
                    context.resources.getString(android.R.string.cancel), null
                )
                .setPositiveButton("提交", null)
                .setTitle(if (type == "new") "新增站点" else "更新站点")
                .create()

        val options = context.resources.getStringArray(R.array.line_type_options)
        val adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, options)

        val autoComplete = binding.editTextType
        autoComplete.setAdapter(adapter)
        autoComplete.setText("B：公交", false) // 默认选中 B

        // 可选：禁止手动输入，只能从下拉选
        autoComplete.setOnItemClickListener { _, _, _, _ ->
            // 选择后的处理
        }

        if (type == "new") {

            alertDialog.show()

            if (isOrderLatLng) {
                binding.editTextLongitude.setText(latLng.longitude.toString())
                binding.editTextLatitude.setText(latLng.latitude.toString())
            }

            if (name.isNotEmpty()) {
                binding.editTextCnName.setText(name)
            }

            alertDialog.getButton(AlertDialog.BUTTON_NEUTRAL).text = ""

        } else if (type == "update") {

            binding.editTextCnName.setText(oldStation.cnName)
            binding.editTextEnName.setText(oldStation.enName)

            val options = context.resources.getStringArray(R.array.line_type_options)
            val lineTypeText = options.firstOrNull { it.startsWith(oldStation.type) } ?: ""
            binding.editTextType.setText(lineTypeText, false)

            binding.editTextLongitude.setText(oldStation.longitude.toString())
            binding.editTextLatitude.setText(oldStation.latitude.toString())

            alertDialog.show()

            alertDialog.getButton(AlertDialog.BUTTON_NEUTRAL).text = "删除"
            alertDialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener {
                    stationDatabaseHelper.delById(oldStation.id ?: -1)
                    alertDialog.dismiss()
                    onDelDone()
                }
        }

        // 把中文名称翻译成英文名称
        binding.btnTranslate.setOnClickListener {

            val cnName = binding.editTextCnName.text.toString()

            if (cnName.isBlank()) {
                showMsg("请先输入中文名称")
                return@setOnClickListener
            }

            Log.d("Translate", "正在翻译：$cnName")
            binding.btnTranslate.text = "正在翻译"
            binding.btnTranslate.isEnabled = false

            val translationService = TranslationService.getInstance(context)
            translationService.requestTranslation(
                Station(cnName = cnName),
                onSuccess = { translated ->
                    Log.d("Translate", "翻译结果：$translated")
                    binding.btnTranslate.isEnabled = true
                    showMsg("翻译完成")
                    binding.editTextEnName.setText(translated)
                    binding.btnTranslate.text = context.getString(R.string.translate_en)
                },
                onFailure = { e ->
                    Log.e("Translate", "翻译失败", e)
                    binding.btnTranslate.isEnabled = true
                    showMsg("翻译失败：${e?.message}")
                }
            )

        }

        // 获取当前位置
        binding.getCurrentLocation.setOnClickListener {
            // 获取定位权限
            val permissionManager = PermissionManager(context, activity)
            if (!permissionManager.hasLocationPermission()) {
                showRequestLocationPermissionDialog(permissionManager)
                return@setOnClickListener
            }

            // 启动定位
            showMsg("正在定位……")
            val locationClient = AMapLocationClient(context)
            val option = AMapLocationClientOption()
            option.isOnceLocation = true
            locationClient.setLocationOption(option)

            locationClient.setLocationListener { location ->
                if (location.errorCode == 0) {
                    binding.editTextLatitude.setText(location.latitude.toString())
                    binding.editTextLongitude.setText(location.longitude.toString())
                    showMsg("获取定位成功", true)
                } else {
                    showMsg("获取定位失败，请重试", true)
                }
                locationClient.stopLocation()
                locationClient.onDestroy()
            }
            locationClient.startLocation()
        }

        alertDialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val cnName = binding.editTextCnName.text.toString()
                val enName = binding.editTextEnName.text.toString()
                val stationType = binding.editTextType.text.toString().take(1)

                if (cnName == "") {
                    this.showMsg("请填写中文名称")
                    return@setOnClickListener
                }

                if (enName == "") {
                    this.showMsg("请填写英文名称")
                    return@setOnClickListener
                }

                if (binding.editTextLongitude.text.toString() == "") {
                    this.showMsg("请填写经度")
                    return@setOnClickListener
                }

                val longitudeRegex = Regex("(\\d+(\\.\\d+)?)( \\d+(\\.\\d+)?)?")
                if (!binding.editTextLongitude.text.matches(longitudeRegex)) {
                    this.showMsg("经度格式错误")
                    return@setOnClickListener
                }

                if (binding.editTextLatitude.text.toString() == "") {
                    if (!binding.editTextLongitude.text.matches(longitudeRegex)) {
                        this.showMsg("请填写经度")
                        return@setOnClickListener
                    }
                    val latLng = binding.editTextLongitude.text.toString().split(' ')
                    if (latLng.size < 2) {
                        this.showMsg("经纬度格式错误")
                        return@setOnClickListener
                    }
                    binding.editTextLongitude.setText(latLng[0])
                    binding.editTextLatitude.setText(latLng[1])
                }

                val latitudeRegex = Regex("\\d+(\\.\\d+)?")
                if (!binding.editTextLatitude.text.matches(latitudeRegex)) {
                    this.showMsg("纬度格式错误")
                    return@setOnClickListener
                }

                if (binding.editTextLatitude.text.toString() == "") {
                    val latLng = binding.editTextLongitude.text.toString().split(' ')
                    if (latLng.size < 2) {
                        this.showMsg("经纬度格式错误")
                        return@setOnClickListener
                    }
                    binding.editTextLongitude.setText(latLng[0])
                    binding.editTextLatitude.setText(latLng[1])
                }

                if (stationType == "") {
                    this.showMsg("请填写站点类型")
                    return@setOnClickListener
                }

                if (!listOf("C", "B", "U", "T").contains(stationType)) {
                    showMsg("站点类型应为CBUT之一")
                    return@setOnClickListener
                }

                val longitude: Double = binding.editTextLongitude.text.toString().toDouble()
                val latitude: Double = binding.editTextLatitude.text.toString().toDouble()

                val stationNew = Station(null, cnName, enName, longitude, latitude, stationType)

                if (type == "new") {
                    val res = stationDatabaseHelper.insert(stationNew)
                    if (res > 0) {
                        showMsg("已添加站点 ${stationNew.cnName}")
                    } else {
                        showMsg("添加失败，返回码 $res")
                    }
                } else if (type == "update") {
                    stationDatabaseHelper.updateById(oldStation.id!!, stationNew)
                }

                onAddDone()
                alertDialog.cancel()


            }


    }

    fun onSubmitLineDialog(
        alertBinding: DialogLineInfoBinding,
        type: String,
        lineId: Int?,
        onDone: () -> Unit = {}
    ): Boolean {

        val name = alertBinding.editTextName.text.toString()
        var upLineStation = alertBinding.editTextUpLineStation.text.toString()
        var downLineStation = alertBinding.editTextDownLineStation.text.toString()
        val lineType = alertBinding.editTextType.text.toString()
        val isRingRoute = alertBinding.editIsRingRoute.isChecked

//            val isUpAndDownInvert = alertBinding.editTextIsUpAndDownInvert.isChecked

        if (name == "") {
            showMsg("请填写路线名称")
            return false
        }

        val lineStationRegex = Regex("\\d+ \\d+( \\d+)*")

        if (!upLineStation.matches(lineStationRegex) && !downLineStation.matches(
                lineStationRegex
            )
        ) {
            showMsg("路线站点未填写或格式错误")
            return false
        }

        if (lineType == "") {
            showMsg("请填写路线类型")
            return false
        }

        if (!listOf("C", "B", "U", "T").contains(lineType)) {
            showMsg("路线类型应为CBUT之一")
            return false
        }

        // 非环线
        if (!isRingRoute) {
            if (upLineStation == "") {
                val downLineStationList = downLineStation.split(' ')
                upLineStation = downLineStationList.reversed().joinToString(" ")
                showMsg("已自动反转下行作为上行")
            }

            if (downLineStation == "") {
                val upLineStationList = upLineStation.split(' ')
                downLineStation = upLineStationList.reversed().joinToString(" ")
                showMsg("已自动反转上行作为下行")
            }
        }

        // 环线
        if (isRingRoute) {
            if (upLineStation == "") {
                showMsg("请输入该环线的上行作为唯一方向")
                return false
            }
        }

        val stationDatabaseHelper = StationDatabaseHelper.getInstance(context)
        val lineDatabaseHelper = LineDatabaseHelper.getInstance(context)


        //查找是否输入了不存在的站点
        val upLineStationList = upLineStation.split(' ')
        val downLineStationList = downLineStation.split(' ')
        var stationList: List<Station>
        for (stationIdStr in upLineStationList) {
            stationList = stationDatabaseHelper.queryById(stationIdStr.toInt())
            if (stationList.isEmpty()) {
                showMsg("上行站点 $stationIdStr 不存在")
                return false
            }
        }
        if (!isRingRoute) {
            for (stationIdStr in downLineStationList) {
                stationList = stationDatabaseHelper.queryById(stationIdStr.toInt())
                if (stationList.isEmpty()) {
                    showMsg("下行站点 $stationIdStr 不存在")
                    return false
                }
            }
        }

        val line =
            Line(
                lineId,
                name,
                upLineStation,
                downLineStation,
                "",
                "",
                "",
                true,
                lineType,
                isRingRoute
            )

        if (type == "new") {
            lineDatabaseHelper.insert(line)
        }

        if (type == "update") {
            if (lineId == null) {
                showMsg("路线ID未知")
                return false
            }
            lineDatabaseHelper.updateById(lineId, line)
        }

        onDone()
        return true

    }

    /**
     * 从设置中获取报站表达式
     * @param stationState （Next：下一站）（WillArrive：即将到站）（Arrive：进站）
     * @param stationType （Default：常规站）（Second：第二站）（Starting：起点站）（Terminal：终点站）
     * @return 相应的报站表达式。如果stationType不为Default，且没有查询到填写值，则返回Default的值
     */
    fun getAnnouncementFormat(stationState: String, stationType: String): String {

        loadAnnouncementFormatFromConfig()

        val exp = prefs.getString("${stationType}${stationState}AnnouncementExpression", "")!!
        return if (exp == "" && stationType != "Default")
            prefs.getString("Default${stationState}AnnouncementExpression", "")!!
        else
            exp

    }

    /**
     * 从表达式中提取报站内容（分词器）
     * @param exp 报站表达式
     * @return 提取后的列表，如果表达式不合法，返回["ERROR", "不合法的内容"]
     */
    fun getAnnouncements(exp: String): ArrayList<String> {

        val lineList = exp.split("\n")
        val anList = ArrayList<String>()

        for (line in lineList) {
            val itemList = line.split("|")
            val itemRegex = Regex("^(?!(.*[|<>])).*$")

            val anKeywordList = getDefaultKeywordList()

            for (item in itemList) {
                if (anKeywordList.contains(item)) {
                    anList.add(item)
                } else {
                    if ((itemRegex.matches(item) && item != "") ||
                        (item.length >= 3 && item.substring(1, 3) == "ms")
                    ) {
                        anList.add(item)
                    } else if (item.startsWith("<blank") && item.endsWith(">")) {
                        anList.add(item)
                    } else {
                        return ArrayList(listOf("ERROR", item))
                    }
                }
            }
        }

        return anList
    }

    var hasGetLangList = false
    var myLangList = ArrayList<String>()

    /**
     * 获取语种列表
     * */
    fun getLangList(): ArrayList<String> {

        val defaultLangList = listOf("cn", "en")
        for (defaultLang in defaultLangList) {
            if (!myLangList.contains(defaultLang))
                myLangList.add(defaultLang)
        }

        if (hasGetLangList)
            return myLangList

        if (!isGrantManageFilesAccessPermission()) {
            return myLangList
        }

        val dir = File("$appRootPath/Media/${getAnnouncementLibrary()}")
        val cnDir = File("$appRootPath/Media/${getAnnouncementLibrary()}/cn")
        val enDir = File("$appRootPath/Media/${getAnnouncementLibrary()}/en")

        if (!cnDir.exists()) {
            cnDir.mkdirs()
        }

        if (!enDir.exists()) {
            enDir.mkdirs()
        }

        val langFolderList = dir.walk()
            .filter { it.isDirectory && it.path.split("/").size == dir.path.split("/").size + 1 }
            .toList()

        for (langFolder in langFolderList) {
            if (!myLangList.contains(langFolder.name))
                myLangList.add(langFolder.name)
        }

        hasGetLangList = true

        return myLangList
    }

    /**
     * 获取报站语音库列表
     * */
    fun getAnnouncementLibraryList(): List<String> {

        if (!isGrantManageFilesAccessPermission()) {
            return ArrayList()
        }

        val file = File("$appRootPath/Media/")
        val fileList = file.walk()
            .filter { it.isDirectory && it.path.split("/").size == file.path.split("/").size + 1 }
            .toList()

        val list = ArrayList<String>()
        for (file in fileList) {
            list.add(file.name)
        }
        return list
    }

    fun requestManageFilesAccessPermission(activity: Activity) {
        if (!isGrantManageFilesAccessPermission()) {
            MaterialAlertDialogBuilder(context, R.style.CustomAlertDialogStyle)
                .setTitle(context.getString(R.string.request_manage_files_access_permission_title))
                .setMessage(context.getString(R.string.request_manage_files_access_permission_text))
                .setPositiveButton(context.getString(R.string.request_manage_files_access_permission_to_grant)) { _, _ ->
                    val permissionManager = PermissionManager(context, activity)
                    permissionManager.requestManageFilesAccessPermission()
                }.setNegativeButton(context.getString(android.R.string.cancel), null).create()
                .show()
        }
    }

    fun isGrantManageFilesAccessPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager()
        } else {
            val perms = listOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            for (p in perms) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        p
                    ) != PackageManager.PERMISSION_GRANTED
                )
                    return false
            }
            return true
        }
    }

    fun getStationStateList(): List<String> {
        return listOf("Next", "WillArrive", "Arrive")
    }

    fun getStationPosotionList(): List<String> {
        return listOf("Default", "Starting", "Second", "Terminal")
    }

    fun loadAnnouncementFormatFromConfig() {

        if (!isGrantManageFilesAccessPermission()) {
            return
        }

        // 读取config.json
        val configFile = File("$appRootPath/Media/${getAnnouncementLibrary()}/config.json")

        if (!configFile.exists()) {
            copyDefaultConfig()
        }

        val configElem = JsonParser.parseString(configFile.readText())
        val configObj = configElem.asJsonObject
        val formatObj = configObj.get("announcementFormat").asJsonObject

        prefs.edit {
            for (stationState in getStationStateList()) {
                val stateObj = formatObj.get(stationState).asJsonObject
                for (stationType in getStationPosotionList()) {
                    val format = stateObj.get(stationType).asString
                    putString("${stationType}${stationState}AnnouncementExpression", format)
                }
            }
        }

    }

    fun updateAnnouncementFormatConfig(
        stationType: String,
        stationState: String,
        newValue: String
    ) {

        if (!isGrantManageFilesAccessPermission()) {
            return
        }

        // 读取config.json
        val configFile = File("$appRootPath/Media/${getAnnouncementLibrary()}/config.json")
        if (!configFile.exists()) {
            copyDefaultConfig()
        }

        val configElem = JsonParser.parseString(configFile.readText())
        val configObj = configElem.asJsonObject
        val formatObj = configObj.get("announcementFormat").asJsonObject
        val stateObj = formatObj.get(stationState).asJsonObject
        stateObj.addProperty(stationType, newValue)

        val gson = GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create()
        val configJsonStr = gson.toJson(configElem)

        val writer = FileWriter(configFile)
        writer.write(configJsonStr)
        writer.flush()


    }

    fun copyDefaultConfig() {

        if (!isGrantManageFilesAccessPermission()) {
            return
        }

        val dir = File("$appRootPath/Media/${getAnnouncementLibrary()}")
        val outputFile = File("${dir.path}/config.json")

        Log.d(tag, "$appRootPath/Media/${getAnnouncementLibrary()}")

        if (!dir.exists()) {
            dir.mkdirs()
        }

        if (!outputFile.exists()) {
            outputFile.createNewFile()
        }

        val defaultJsonIS = context.resources.openRawResource(R.raw.announcement_default_config)
        val bufferedReader = BufferedReader(InputStreamReader(defaultJsonIS))

        val fileWriter = FileWriter(outputFile)
        var line = bufferedReader.readLine()
        var jsonStr = ""
        while (line != null) {
            jsonStr += line + "\n"
            line = bufferedReader.readLine()
        }

        Log.d(tag, "" + jsonStr)
        fileWriter.write(jsonStr)

        fileWriter.flush()
        bufferedReader.close()
        defaultJsonIS.close()
    }

    fun showRequestLocationPermissionDialog(permissionManager: PermissionManager) {

//        Log.d("showRequestLocationPermissionDialog", Log.getStackTraceString(Throwable()))

        try {
            MaterialAlertDialogBuilder(context, R.style.CustomAlertDialogStyle)
                .setTitle("要启用定位服务吗？")
                .setMessage("需要位置权限用于自动报站")
                .setPositiveButton(context.getString(R.string.request_manage_files_access_permission_to_grant)) { _, _ ->
                    permissionManager.requestLocationPermission()
                }
                .setNegativeButton(context.getString(android.R.string.cancel), null)
                .create()
                .show()
        } catch (e: Exception) {
            e.printStackTrace()
        }

    }


    fun getEsText(): String {
        val default =
            "<nscn>|就要到了|5|W\n" +
                    "Next|<nsen>|3|W\n" +
                    "下一站|<nscn>|5|N\n" +
                    "Next|<nsen>|3|N\n" +
                    "<nscn>|到了|5|A\n" +
                    "The Station|<nsen>|3|A\n" +
                    "<sscn>|<tscn>|5|B\n" +
                    "<ssen>|<tsen>|3|B\n" +
                    "全国文明城市 桂林欢迎您|安全驾驶 文明出行|5|D\n" +
                    "<hour>:<minute>:<second>|<speed>km/h|5|R"
        return prefs.getString("esText", default) ?: default
    }

    /**
     * 获取电显显示内容列表
     * @return
     * */
    fun getEsList(text: String): ArrayList<EsItem> {

        val esList = ArrayList<EsItem>()

        if (text == "") {
            return esList
        }

        val lines = text.split('\n')

        val keywordList = getDefaultKeywordList()
        val numReg = Regex("^[1-9]\\d*$")

        for (i in lines.indices) {
            val items = lines[i].split('|')

            if (items.size != 4) {
                esList.clear()
                esList.add(EsItem("第${i + 1}行参数不正确，请检查格式", "", -1))
                return esList
            } else {
                for (j in items.indices) {
                    // 检查左右文本 todo 关键词判断
                    if (j == 0 || j == 1) {

                    }
                    // 检查最短显示时间和内容类型
                    else if (j == 2) {
                        if (!numReg.matches(items[j])) {
                            esList.clear()
                            esList.add(
                                EsItem(
                                    "第${i + 1}行最短显示时间必须为正整数",
                                    "请前往设置修改",
                                    -1
                                )
                            )
                            return esList
                        }
                    }
                    // 检查内容类型
                    else if (j == 3) {
                        if (!items[j].contains(Regex("[DNWASCTBR]"))) {
                            esList.clear()
                            esList.add(
                                EsItem(
                                    "第${i + 1}行内容类型需选填DNWASCTBR其一",
                                    "请前往设置修改",
                                    -1
                                )
                            )
                            return esList
                        }
                    }
                }
            }
            esList.add(EsItem(items[0], items[1], items[2].toInt(), items[3]))
        }
        return esList
    }

    fun getDefaultKeywordList(): ArrayList<String> {
        val keywordList =
            ArrayList<String>(
                listOf(
                    "<line>",
                    "<time>",
                    "<year>",
                    "<years>",
                    "<month>",
                    "<date>",
                    "<hour>",
                    "<minute>",
                    "<second>",
                    "<speed>"
                )
            )

        for (lang in getLangList()) {
            keywordList.add("<ns$lang>")
            keywordList.add("<ss$lang>")
            keywordList.add("<ts$lang>")
            keywordList.add("<ms$lang>")
        }
        return keywordList
    }

    fun getEsNextWord(): String {
        return prefs.getString("esNextWord", "下一站") ?: "下一站"
    }

    fun getEsWillArriveWord(): String {
        return prefs.getString("esWillArriveWord", "即将到达") ?: "即将到达"
    }

    fun getEsArriveWord(): String {
        return prefs.getString("esArriveWord", "到达") ?: "到达"
    }

    fun getEsSpeed(): Int {
        return prefs.getInt("esSpeed", 150)
    }

    fun getEsFinishPositionOfLastWord(): Float {
        return prefs.getFloat("esFinishPositionOfLastWord", 0F)
    }

    fun getLibVoiceCount(lang: String): Int {

        if (!isGrantManageFilesAccessPermission()) {
            return 0
        }

        val dir = File("$appRootPath/Media/${getAnnouncementLibrary()}/${lang}")
        if (!dir.exists()) {
            return 0
        }

        val commonDir = File("$appRootPath/Media/${getAnnouncementLibrary()}/${lang}/common")
        val stationDir = File("$appRootPath/Media/${getAnnouncementLibrary()}/${lang}/station")

        val commonVoiceList = commonDir.walk()
            .filter { it.isFile }
            .toList()

        val stationVoiceList = stationDir.walk()
            .filter { it.isFile }
            .toList()

        return commonVoiceList.size + stationVoiceList.size
    }

    fun simplifyFraction(numerator: Int, denominator: Int): Pair<Int, Int> {
        require(denominator != 0) { "分母不能为零" }

        val gcd = greatestCommonDivisor(abs(numerator), abs(denominator))
        val simplifiedNum = numerator / gcd
        val simplifiedDen = denominator / gcd

        // 确保分母始终为正数
        return if (simplifiedDen < 0) {
            Pair(-simplifiedNum, -simplifiedDen)
        } else {
            Pair(simplifiedNum, simplifiedDen)
        }
    }

    // 计算最大公约数的辅助函数（使用欧几里得算法）
    fun greatestCommonDivisor(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val temp = y
            y = x % y
            x = temp
        }
        return x
    }


    fun getIfDarkMode(): Boolean {
        val nightModeFlags: Int =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES
    }

    fun dp2px(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp, Resources.getSystem().displayMetrics
        ).toInt()
    }

    fun extractNWA(reg: Regex, input: String): String {
        return reg.findAll(input)
            .joinToString("") { it.value }
    }

    fun openHelperDialog(title: String, url: String) {
        val urlList = listOf("GitHub", "Gitee")
        MaterialAlertDialogBuilder(context, R.style.CustomAlertDialogStyle)
            .setTitle(title)
            .setSingleChoiceItems(urlList.toTypedArray(), -1) { dialog, which ->
                dialog.dismiss()
                val uriStr = when (which) {
                    0 -> "https://github.com/Shiyue0x0/MicroBusAnnouncer/blob/master/$url"
                    1 -> "https://gitee.com/shiyue0x0/micro-bus-announcer/blob/master/$url"
                    else -> "https://github.com/Shiyue0x0/MicroBusAnnouncer/blob/master/$url"
                }
                openUri(uriStr)
            }
            .show()
    }

    lateinit var stationLangTableList: JsonArray


    /**
     * 根据站点中文名称获取对应语言名称
     * @param cnName 要查找的中文名
     * @param lang 要获取的语言
     * @return cn返回中文名本身，en返回站点在本地数据库的英文名称，其他的从stationLangTable.json查找
     * 查找失败，则返回中文名本身
     * */
    fun getStationNameFromCn(cnName: String, lang: String, station: Station?): String {

        var matchedEnName = false

        var enName = cnName
        if (lang == "en") {
            val stationDatabaseHelper = StationDatabaseHelper.getInstance(context)
            val queryStationList = stationDatabaseHelper.queryByCnName(cnName)
            if (queryStationList.firstOrNull() != null) {
                if (queryStationList.first().enName.isNotEmpty()) {
                    enName = queryStationList.first().enName
                    matchedEnName = true
                }
            }
        }

        if (!isGrantManageFilesAccessPermission()) {
            return if (lang == "en") enName else cnName
        }

        // TableList 仅加载一次
        if (!this::stationLangTableList.isInitialized) {

            val langTableFile = File("$appRootPath/stationLangTable.json")

            if (!langTableFile.exists()) {
//            showMsg("stationLangTable.json文件不存在，请先创建")
                return if (lang == "en") enName else cnName
            }

            val element = JsonParser.parseString(langTableFile.readText())

            if (!element.isJsonArray)
                return if (lang == "en") enName else cnName

            stationLangTableList = element.asJsonArray
        }

        val stationList = stationLangTableList

        for (station in stationList) {

            val obj = station.asJsonObject

            if (obj.get("cn") == null || obj.get("cn").asString != cnName)
                continue

            if (lang == "cn" && obj.get("cnrp") != null) {
                return obj.get("cnrp").asString
            }

            if (lang == "en" && obj.get("enrp") != null) {
                return obj.get("enrp").asString
            }

            if (obj.get(lang) != null)
                return obj.get(lang).asString

        }


        val resName = if (lang == "en") {
            enName
        } else {
            cnName
        }

        // TODO  在线翻译
        if (getIsEnableOnlineTranslation() && lang == "en" && !matchedEnName && station != null) {
            Log.d("Translate", "onLineTranslate:  $cnName")
            Handler(Looper.getMainLooper()).post {
                val translationService = TranslationService.getInstance(context)
                translationService.requestTranslation(
                    station,
                    onSuccess = { translated -> Log.d("Translate", "翻译结果：$translated") },
                    onFailure = { e -> Log.e("Translate", "翻译失败", e) }
                )
            }
        }
        return resName

    }

    lateinit var voiceTextList: JsonArray


    /**
     * 根据[sourceText]从[voiceTextList]中查找播报使用的文本
     * jsonObject格式：{"sourceText":"Xinyi Market","voiceText":"信义 Market"}
     * @param sourceText 要查找的文本
     * @return 对应的播报文本
     * 查找失败，则返回文本
     * */
    fun getVoiceText(sourceText: String): String {

        // TableList 仅加载一次
        if (!this::voiceTextList.isInitialized) {

            val tableFile = File("$appRootPath/voiceTextList.json")

            // 表文件不存在，返回原值
            if (!tableFile.exists()) {
                return sourceText
            }

            val element = JsonParser.parseString(tableFile.readText())
            if (!element.isJsonArray)
                return sourceText

            voiceTextList = element.asJsonArray

        }

        val voiceList = voiceTextList

        for (voice in voiceList) {
            val obj = voice.asJsonObject
            if (obj.get("sourceText") == null || obj.get("sourceText").asString != sourceText)
                continue
            return obj.get("voiceText").asString
        }

        return sourceText
    }

    fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val lat1Rad = Math.toRadians(lat1)
        val lon1Rad = Math.toRadians(lon1)
        val lat2Rad = Math.toRadians(lat2)
        val lon2Rad = Math.toRadians(lon2)

        val dLon = lon2Rad - lon1Rad

        val y = sin(dLon) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(dLon)

        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360) % 360  // 规范化到0-360度

        return bearing
    }

    fun getDefaultLineComparator(): Comparator<Line> {

        val numReg = "\\d+".toRegex()
        return Comparator { line1: Line, line2: Line ->
//            val diff = line1.name.length - line2.name.length
//            if (diff != 0) {
//                diff
//            } else {
            val line1NumRes = numReg.find(line1.name)
            val line2NumRes = numReg.find(line2.name)

            if (line1NumRes == null)
                Integer.MAX_VALUE
            else if (line2NumRes == null)
                Integer.MIN_VALUE
            else line1NumRes.value.toInt() - line2NumRes.value.toInt()
//            }
        }
    }

    fun getRandomNumByTime(min: Int, max: Int): Int {
        val randomNum = System.currentTimeMillis()
        return (randomNum % (max - min) + min).toInt()
    }

    fun openUri(uriStr: String) {
        val intent = Intent(Intent.ACTION_VIEW, uriStr.toUri())
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            val webviewIntent = Intent(context, WebviewActivity::class.java)
            webviewIntent.putExtra("uriStr", uriStr)
            context.startActivity(webviewIntent)
        }


    }

    fun insertJsonElement(index: Int, `val`: JsonElement?, currentArray: JsonArray): JsonArray {
        val newArray = JsonArray()
        for (i in 0..<index) {
            newArray.add(currentArray.get(i))
        }
        newArray.add(`val`)

        for (i in index..<currentArray.size()) {
            newArray.add(currentArray.get(i))
        }
        return newArray
    }

    fun isOperationLock(): Boolean {
        return false;
    }

    @SuppressLint("UseKtx")
    fun rotateIcon(context: Context?, icon: Icon, degrees: Float): Icon {
        // 1. 将 Icon 转为 Bitmap
        val bitmap = icon.loadDrawable(context)?.let { drawable ->
            val bmp = createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } ?: return icon

        // 2. 旋转 Bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotatedBitmap = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )

        // 3. 转回 Icon
        return Icon.createWithBitmap(rotatedBitmap)
    }

    fun createTextIcon(text: String, size: Int = 64): Icon {
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)

        // 文字
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.7f
            textAlign = Paint.Align.CENTER
            typeface = context.resources.getFont(R.font.galano_grotesque_bold)
        }

        val paintText = getTextByWidth(text, size * 0.6f, size * 0.6f * 2)

        // 垂直居中
        val metrics = textPaint.fontMetrics
        val y = size / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(paintText, size / 2f, y, textPaint)
        return Icon.createWithBitmap(bitmap)
    }

    fun getTextByWidth(text: String, textSize: Float, maxWidth: Float): String {
        val paint = Paint().apply {
            this.textSize = textSize // 根据你的实际字号设置
            isAntiAlias = true
        }

        var result = ""
        for (char in text) {
            val testText = result + char
            if (paint.measureText(testText) <= maxWidth) {
                result = testText
            } else {
                break
            }
        }
        return result
    }

    fun isViewVisibleOnScreen(view: View): Boolean {
        val rect = Rect()
        // 获取 view 在屏幕中的可见区域
        view.getLocalVisibleRect(rect)
        // 如果 rect 不为空，说明有部分可见
        return !rect.isEmpty
    }

    fun getBottom(): Float {

        val orientation = context.resources.configuration.orientation

        return when (orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                // 横屏逻辑
                16f
            }

            Configuration.ORIENTATION_PORTRAIT -> {
                // 竖屏逻辑
                16f + 72f
            }

            else -> 16f

        }
    }

    fun applyOrientation(view: View) {
        val marginDp = getBottom()
        setViewMarginBottom(view, marginDp)

    }

    fun setViewMarginBottom(view: View, marginDp: Float) {
        val params = view.layoutParams
        if (params is ViewGroup.MarginLayoutParams) {
            val px = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                marginDp,
                view.resources.displayMetrics
            ).toInt()
            if (params.bottomMargin != px) {
                params.bottomMargin = px
                view.layoutParams = params
            }
        }
    }

    fun angleBetween(bearing1: Double, bearing2: Double): Double {
        val diff = abs(bearing1 - bearing2) % 360
        return if (diff > 180) 360 - diff else diff
    }

    @SuppressLint("UseKtx")
    fun getVoiceUrlKey(url: String): String {
        return url.lineSequence().firstOrNull() ?: "default"

    }

    fun restartApp(context: Context) {
        val packageManager = context.packageManager
        // 获取启动 Intent
        val intent = packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val componentName = intent.component ?: return

        // 创建重启任务 Intent
        val restartIntent = Intent.makeRestartActivityTask(componentName)
        context.startActivity(restartIntent)

        // 退出当前进程
        Runtime.getRuntime().exit(0)
    }

    /**
     * 判断两个 LatLng 是否视为同一点。
     * 高德返回坐标通常 6 位小数，这里用 ~5e-5 度（约 5 米）容差。
     */
    fun isSamePoint(a: LatLng, b: LatLng): Boolean {
        val distance = calculateDistance(a.longitude, a.latitude, b.longitude, b.latitude)
        val eps = 10
        return distance < eps
    }


    /**
     * 更改地图模式
     * @param mode 地图模式标识
     * 根据系统UI选择普通或黑夜普通地图，值为0；
     * MAP_TYPE_NORMAL：普通地图，值为1；
     * MAP_TYPE_SATELLITE：卫星地图，值为2；
     * MAP_TYPE_NIGHT 黑夜地图，夜间模式，值为3；
     * MAP_TYPE_NAVI 导航模式，值为4;
     * MAP_TYPE_BUS 公交模式，值为5。
     */
    fun setMapMode(aMap: AMap, mode: Int) {
        if (mode > 0) {
            aMap.mapType = mode
        } else {
            val uiModeManager =
                context.getSystemService(UI_MODE_SERVICE) as UiModeManager
            if (uiModeManager.nightMode == MODE_NIGHT_YES)
                aMap.mapType = MAP_TYPE_NIGHT
            else
                aMap.mapType = MAP_TYPE_NORMAL
        }
    }

    fun getUnknownStation(): Station {
        return Station(
            id = Int.MAX_VALUE,
            cnName = "未知站点",
            enName = "unknown"
        )
    }

    fun onAMapMarkerZoomChange(
        linePathAndStationPointService: List<LinePathAndStationPointService>,
        currentZoom: Float,
        aMapZoomPoint: Float,
        curZoomLevel: LinePathAndStationPointService.MapZoomLevel
    ): LinePathAndStationPointService.MapZoomLevel {
        if (currentZoom >= aMapZoomPoint) {
            // 放大到较高级别，显示详细内容
            if (curZoomLevel == LinePathAndStationPointService.MapZoomLevel.LAGER) {
                linePathAndStationPointService.forEach {
                    it.updAllStationPoint(
                        LinePathAndStationPointService.MapZoomLevel.SMALL
                    )
                }
            }
            return LinePathAndStationPointService.MapZoomLevel.SMALL
        } else {
            // 缩小状态，显示概略内容
            if (curZoomLevel == LinePathAndStationPointService.MapZoomLevel.SMALL) {
                linePathAndStationPointService.forEach {
                    it.updAllStationPoint(
                        LinePathAndStationPointService.MapZoomLevel.LAGER
                    )
                }
            }
            return LinePathAndStationPointService.MapZoomLevel.LAGER
        }
    }

    fun getOnlineLine(
        res: BusLineResult,
        beginIndex: Int,
        endIndex: Int,
        lineId: Int,
//        totalCloudStationList: ArrayList<Station>
    ): Line {
        var upCloudLineStationStr = ""
        var downCloudLineStationStr = ""
        val lineCloudIdList = ArrayList<String>()

        for (x in beginIndex..endIndex) {
            Log.d(
                tag,
                res.busLines[x].toString()
            )
            for (i in res.busLines[x].busStations.indices) {
                val busLine = res.busLines[x]
                lineCloudIdList.add(busLine.busLineId)
                val busStation = busLine.busStations[i]
                Log.d("onlineLine", buildString {
                    append(busStation.busStationId)
                    append("\t")
                    append(busStation.busStationName)
                    append('\t')
                    append(busStation.latLonPoint.longitude)
                    append('\t')
                    append(busStation.latLonPoint.latitude)
                })
//                val id = -totalCloudStationList.size - 1
//                val onlineStation = Station(
//                    id,
//                    busStation.busStationName,
//                    "",
//                    busStation.latLonPoint.longitude,
//                    busStation.latLonPoint.latitude,
//                    "B",
//                    cloudId = busStation.busStationId,
//                )

//                totalCloudStationList.add(onlineStation)
                when (x) {
                    beginIndex -> {
//                        upLineStationStr += "$id "
                        upCloudLineStationStr += "${busStation.busStationId} "
                    }

                    endIndex -> {
//                        downLineStationStr += "$id "
                        downCloudLineStationStr += "${busStation.busStationId} "
                    }
                }
            }
        }
//        utils.showMsg(upLineStationStr)

        val line = Line(
            lineId,
            res.busLines[beginIndex].busLineName,
            "",
            "",
            upCloudLineStationStr,
            downCloudLineStationStr,
            lineCloudIdList.joinToString(" "),
            false
        )

        // 单向路线
        if (beginIndex == endIndex) {
            line.downCloudLineStation = line.upCloudLineStation
        }

        return line
    }

    private val normalFontFamily = GalanoGrotesqueBold.build()

    fun buildGalanoTextStyles(): TextStyles =
        defaultTextStyles().let { base ->
            base.copy(
                main = base.main.copy(fontFamily = normalFontFamily),
                paragraph = base.paragraph.copy(fontFamily = normalFontFamily),
                body1 = base.body1.copy(fontFamily = normalFontFamily),
                body2 = base.body2.copy(fontFamily = normalFontFamily),
                button = base.button.copy(fontFamily = normalFontFamily),
                footnote1 = base.footnote1.copy(fontFamily = normalFontFamily),
                footnote2 = base.footnote2.copy(fontFamily = normalFontFamily),
                headline1 = base.headline1.copy(fontFamily = normalFontFamily),
                headline2 = base.headline2.copy(fontFamily = normalFontFamily),
                subtitle = base.subtitle.copy(fontFamily = normalFontFamily),
                title1 = base.title1.copy(fontFamily = normalFontFamily),
                title2 = base.title2.copy(fontFamily = normalFontFamily),
                title3 = base.title3.copy(fontFamily = normalFontFamily),
                title4 = base.title4.copy(fontFamily = normalFontFamily)
            )
        }

    fun putCloudStations(busLines: List<BusLineItem>) {
        busLines.forEach { line ->
            Log.d("cloudLine", "${line.busLineId} ${line}")
            line.busStations.forEach { station ->
                val cloudStation = Station(
                    0,
                    station.busStationName,
                    "",
                    station.latLonPoint.longitude,
                    station.latLonPoint.latitude,
                    "B",
                    cloudId = station.busStationId
                )
                CloudStationCache.put(cloudStation, line.busLineId)
//                Log.d("cloudStationAll", "")
//                CloudStationCache.getAll().forEach { Log.d("cloudStationAll", it.toString()) }
            }
        }
    }

    fun getStationStatus(status: Int): String {
        return when (status) {
            StationStatus.ON_NEXT -> "下一站"
            StationStatus.ON_WILL_ARRIVE -> "即将到站"
            StationStatus.ON_ARRIVE -> "到站"
            else -> ""
        }
    }

    fun loadVectorBitmap(
        context: Context,
        resId: Int,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val drawable = AppCompatResources.getDrawable(context, resId)
            ?: error("Drawable not found")

        val bitmap = Bitmap.createBitmap(
            widthPx,
            heightPx,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)

        drawable.setBounds(0, 0, widthPx, heightPx)
        drawable.draw(canvas)

        return bitmap
    }

}