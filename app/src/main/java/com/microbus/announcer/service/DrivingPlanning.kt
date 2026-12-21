package com.microbus.announcer.service

import android.content.Context
import android.util.Log
import com.amap.api.maps.model.LatLng
import com.microbus.announcer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import androidx.core.content.edit

class DrivingPlanning(context: Context) {

    private val appContext = context.applicationContext
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    private val apiKey = appContext.getString(R.string.amapKey_web)

    companion object {
        private const val URL_DRIVING = "https://restapi.amap.com/v5/direction/driving"
        private const val PREF_NAME = "driving_planning_cache"
        private const val PREF_KEY_PREFIX = "seg_"
    }

    /** 分段 */
    data class Step(
        /** 分段所属的[起点 + 途径点 + 终点]下标
         * 0表示起点到下一个途径点（没有途径点就是destination）的分段
         * 1表示第1个途径点到下一个途径点（没有途径点就是destination）的分段
         * 2表示第2个途径点到下一个途径点（没有途径点就是destination）的分段
         * ...
         */
        var waypoint_index: Int,
        /** 行驶指示 */
        val instruction: String,
        /** 进入道路方向 */
        val orientation: String,
        /** 分段道路名称 */
        val road_name: String,
        /** 分段距离信息 */
        val step_distance: String,
        /** 详细导航动作指令
         *  action：导航主要动作指令
         *  assistant_action：导航辅助动作指令*/
        val navi: Map<String, String>,
        /**  分路段坐标点列表 */
        var polyline: List<LatLng>
    )

    /**
     * 驾车路径规划（按相邻站点分段请求，段级缓存持久化到 SharedPreferences）
     *
     * @param origin 起点 "经度,纬度"
     * @param destination 终点 "经度,纬度"
     * @param waypoints 途经点 "lon,lat;lon,lat;..."，可为 null
     * @return 合并后的高德风格 JSON（结构与单次返回兼容），失败返回 null
     */
    suspend fun planDrivingRoute(
        origin: String,
        destination: String,
        waypoints: String?
    ): String = withContext(Dispatchers.IO) {

        // 1. 解析出完整站点序列：origin -> wp1 -> ... -> destination
        val points = buildPointList(origin, destination, waypoints)

        // 2. 逐段请求（相邻站点为一段），收集每段的 Step 列表
        val segmentSteps = mutableListOf<List<Step>>()
        for (i in 0 until points.size - 1) {
//            if (i > 0) {
//                delay(400.milliseconds)
//            }
            val segOrigin = points[i]
            val segDest = points[i + 1]
            val steps = fetchSegmentSteps(segOrigin, segDest, i)
            segmentSteps.add(steps)
        }

        // 3. 合并成"高德风格" JSON 返回
        mergeStepsToRouteJson(origin, destination, segmentSteps)
    }

    /**
     * 驾车路径规划，逐段请求，并在每段请求完成后通过 [onProgress] 返回当前完整路径。
     *
     * 进度快照中：
     * - 已请求过的段使用实际获取到的 Step（缓存命中也算已获取；请求失败则使用该段的兜底 Step）；
     * - 尚未请求的段先用仅含该段起点和终点的一个兜底 Step 占位。
     *
     * [onProgress] 在调用方的协程上下文中回调（请求本身在 IO 线程执行）。
     *
     * @param origin 起点 "经度,纬度"
     * @param destination 终点 "经度,纬度"
     * @param waypoints 途经点 "lon,lat;lon,lat;..."，可为 null
     * @param onProgress 每段请求完成后的进度回调，参数为当前完整 Step 列表
     * @return 所有分段请求完成后的最终 Step 列表
     */
    suspend fun planDrivingSteps(
        origin: String,
        destination: String,
        waypoints: String?,
        onProgress: ((List<Step>) -> Unit)? = null
    ): List<Step> {
        val points = buildPointList(origin, destination, waypoints)
        val segmentCount = (points.size - 1).coerceAtLeast(0)
        val fetchedSegments = arrayOfNulls<List<Step>>(segmentCount)
        var currentSteps: List<Step> = emptyList()

        for (i in 0 until segmentCount) {
            // 阻塞网络请求放到 IO 线程，回调留在调用方上下文（MainFragment 中即主线程）
            fetchedSegments[i] = withContext(Dispatchers.IO) {
                fetchSegmentSteps(points[i], points[i + 1], i)
            }
            currentSteps = buildProgressSteps(points, fetchedSegments)
            onProgress?.invoke(currentSteps)
        }

        return currentSteps
    }

    /** 解析出完整站点序列：origin -> wp1 -> ... -> destination */
    private fun buildPointList(
        origin: String,
        destination: String,
        waypoints: String?
    ): List<String> {
        val waypointList: List<String> = waypoints
            ?.split(";")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val points = mutableListOf<String>()
        points.add(origin)
        points.addAll(waypointList)
        points.add(destination)
        return points
    }

    /**
     * 组装当前进度下的完整 Step 列表：
     * 已获取的段使用实际 Step，未获取的段用仅含该段起点和终点的 Step 占位。
     * 每次快照都复制一份已获取段的 Step/polyline，避免绘制补点时反复修改同一批对象。
     */
    private fun buildProgressSteps(
        points: List<String>,
        fetchedSegments: Array<List<Step>?>
    ): List<Step> {
        val result = mutableListOf<Step>()
        for (i in 0 until points.size - 1) {
            val segmentSteps = fetchedSegments[i]
            if (segmentSteps != null) {
                result.addAll(segmentSteps.map { step ->
                    step.copy(polyline = step.polyline.toList())
                })
            } else {
                result.add(buildFallbackStep(points[i], points[i + 1], i))
            }
        }
        return result
    }

    /**
     * 获取单段的 Step 列表：
     * 1. 先查 SharedPreferences 缓存（key = "lon1,lat1|lon2,lat2"）
     * 2. 未命中则请求；成功则写入缓存
     * 3. 失败则返回仅含该段起点和终点的兜底 Step，且不写缓存
     *
     * @param segmentIndex 该段在整条路线中的序号（0 开始），用于赋 waypoint_index
     */
    private fun fetchSegmentSteps(
        segOrigin: String,
        segDest: String,
        segmentIndex: Int
    ): List<Step> {
        val cacheKey = PREF_KEY_PREFIX + "$segOrigin|$segDest"

        // 1. 查缓存
        val cached = readCache(cacheKey)
        if (cached != null) {
            Log.d("L47", "segment cache hit: $cacheKey")
            cached.forEach { it.waypoint_index = segmentIndex }
            return cached
        }

        Thread.sleep(400)

        // 2. 请求
        val body = requestOnce(segOrigin, segDest)
        if (body != null) {
            val steps = parseSteps(body)
            if (steps.isNotEmpty()) {
                steps.forEach { it.waypoint_index = segmentIndex }
                writeCache(cacheKey, steps)
                return steps
            }
        }

        // 3. 失败兜底：仅含该段起点和终点的一个 Step，不写缓存
        Log.d("L47", "segment request failed, fallback: $cacheKey")
        return listOf(buildFallbackStep(segOrigin, segDest, segmentIndex))
    }

    /** 构造兜底 Step：只含起点和终点两个坐标点 */
    private fun buildFallbackStep(segOrigin: String, segDest: String, segmentIndex: Int): Step {
        val polyline = mutableListOf<LatLng>()
        parseLatLng(segOrigin)?.let { polyline.add(it) }
        parseLatLng(segDest)?.let { polyline.add(it) }
        return Step(
            waypoint_index = segmentIndex,
            instruction = "",
            orientation = "",
            road_name = "",
            step_distance = "",
            navi = emptyMap(),
            polyline = polyline
        )
    }

    private fun parseLatLng(pair: String): LatLng? {
        val parts = pair.split(",")
        if (parts.size != 2) return null
        val lon = parts[0].trim().toDoubleOrNull() ?: return null
        val lat = parts[1].trim().toDoubleOrNull() ?: return null
        return LatLng(lat, lon)
    }

    // ---------------------- 缓存（SharedPreferences） ----------------------

    private fun readCache(key: String): List<Step>? {
        val prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(key, null) ?: return null
        return try {
            deserializeSteps(jsonStr)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun writeCache(key: String, steps: List<Step>) {
        try {
            val prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit {putString(key, serializeSteps(steps)) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun serializeSteps(steps: List<Step>): String {
        val arr = JSONArray()
        for (step in steps) {
            val polylineStr = step.polyline.joinToString(";") {
                "${it.longitude},${it.latitude}"
            }
            val naviJson = JSONObject()
            step.navi.forEach { (k, v) -> naviJson.put(k, v) }
            arr.put(
                JSONObject()
                    .put("waypoint_index", step.waypoint_index)
                    .put("instruction", step.instruction)
                    .put("orientation", step.orientation)
                    .put("road_name", step.road_name)
                    .put("step_distance", step.step_distance)
                    .put("navi", naviJson)
                    .put("polyline", polylineStr)
            )
        }
        return arr.toString()
    }

    private fun deserializeSteps(jsonStr: String): List<Step> {
        val result = mutableListOf<Step>()
        val arr = JSONArray(jsonStr)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val polyline = mutableListOf<LatLng>()
            val polylineStr = obj.optString("polyline", "")
            if (polylineStr.isNotEmpty()) {
                polylineStr.split(";").forEach { pair ->
                    val parts = pair.split(",")
                    if (parts.size == 2) {
                        val lon = parts[0].trim().toDoubleOrNull()
                        val lat = parts[1].trim().toDoubleOrNull()
                        if (lon != null && lat != null) {
                            polyline.add(LatLng(lat, lon))
                        }
                    }
                }
            }
            val navi = mutableMapOf<String, String>()
            obj.optJSONObject("navi")?.let { naviJson ->
                naviJson.keys().forEach { key ->
                    navi[key] = naviJson.optString(key, "")
                }
            }
            result.add(
                Step(
                    waypoint_index = obj.optInt("waypoint_index", -1),
                    instruction = obj.optString("instruction", ""),
                    orientation = obj.optString("orientation", ""),
                    road_name = obj.optString("road_name", ""),
                    step_distance = obj.optString("step_distance", ""),
                    navi = navi,
                    polyline = polyline
                )
            )
        }
        return result
    }

    // ---------------------- 请求与解析 ----------------------

    /**
     * 单次请求
     * 返回原始 JSON 字符串；网络异常或非 200 返回 null
     */
    private fun requestOnce(origin: String, destination: String): String? {
        val formBodyBuilder = FormBody.Builder()
            .add("key", apiKey)
            .add("origin", origin)
            .add("destination", destination)
            .add("strategy", "2")
            .add("show_fields", "navi,polyline")


        val request = Request.Builder()
            .url(URL_DRIVING)
            .post(formBodyBuilder.build())
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body.string()
                if (!response.isSuccessful) {
                    Log.e(
                        "L47",
                        "requestOnce HTTP failed: code=${response.code}, " +
                                "message=${response.message}, origin=$origin, destination=$destination, " +
                                "body=$bodyStr"
                    )
                    return null
                }
                // 高德业务失败：HTTP 200 但 status != 1，打印 info/infocode 便于定位
                if (bodyStr.isNotEmpty()) {
                    try {
                        val json = JSONObject(bodyStr)
                        val status = json.optString("status", "")
                        if (status != "1") {
                            Log.e(
                                "L47",
                                "requestOnce amap business failed: status=$status, " +
                                        "info=${json.optString("info")}, " +
                                        "infocode=${json.optString("infocode")}, " +
                                        "origin=$origin, destination=$destination,"
                            )
                        }
                    } catch (e: Exception) {
                        Log.e("L47", "requestOnce parse body failed: ${e.message}, body=$bodyStr")
                    }
                }
                bodyStr
            }
        } catch (e: IOException) {
            Log.e(
                "L47",
                "requestOnce IOException: ${e.javaClass.simpleName}: ${e.message}, " +
                        "origin=$origin, destination=$destination",
                e
            )
            null
        } catch (e: Exception) {
            Log.e(
                "L47",
                "requestOnce unexpected error: ${e.javaClass.simpleName}: ${e.message}, " +
                        "origin=$origin, destination=$destination",
                e
            )
            null
        }
    }

    /**
     * 将高德风格 JSON 中的 steps 解析为 List<Step>
     */
    private fun parseSteps(jsonStr: String): List<Step> {
        val result = mutableListOf<Step>()
        try {
            val root = JSONObject(jsonStr)
            if (root.optString("status") != "1") return result

            val route = root.optJSONObject("route") ?: return result
            val paths = route.optJSONArray("paths") ?: return result
            if (paths.length() == 0) return result

            val path = paths.getJSONObject(0) // strategy=2 只有一条
            val steps = path.optJSONArray("steps") ?: return result

            for (i in 0 until steps.length()) {
                val stepJson = steps.getJSONObject(i)

                // 1) 解析 polyline（"lon,lat;lon,lat;..."）
                val polyline = mutableListOf<LatLng>()
                val polylineStr = stepJson.optString("polyline", "")
                if (polylineStr.isNotEmpty()) {
                    polylineStr.split(";").forEach { pair ->
                        val parts = pair.split(",")
                        if (parts.size == 2) {
                            val lon = parts[0].trim().toDoubleOrNull()
                            val lat = parts[1].trim().toDoubleOrNull()
                            if (lon != null && lat != null) {
                                polyline.add(LatLng(lat, lon)) // LatLng(latitude, longitude)
                            }
                        }
                    }
                }

                // 2) 解析 navi（键值对，值可能为 String 或 JSONObject，统一转字符串）
                val navi = mutableMapOf<String, String>()
                val naviJson = stepJson.optJSONObject("navi")
                if (naviJson != null) {
                    naviJson.keys().forEach { key ->
                        navi[key] = naviJson.optString(key, "")
                    }
                }

                result.add(
                    Step(
                        waypoint_index = stepJson.optInt("waypoint_index", -1),
                        instruction = stepJson.optString("instruction", ""),
                        orientation = stepJson.optString("orientation", ""),
                        road_name = stepJson.optString("road_name", ""),
                        step_distance = stepJson.optString("step_distance", ""),
                        navi = navi,
                        polyline = polyline
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }

    /**
     * 将逐段解析出的 Step 列表合并成"高德风格" JSON：
     * {
     *   "status":"1", "info":"OK", "count":"1",
     *   "route": {
     *     "origin":"...", "destination":"...",
     *     "paths":[ { "distance":"...", "duration":"...",
     *                 "steps":[ 所有段的 steps 顺序拼接 ] } ]
     *   }
     * }
     */
    private fun mergeStepsToRouteJson(
        origin: String,
        destination: String,
        segmentSteps: List<List<Step>>
    ): String {
        val mergedSteps = JSONArray()
        var totalDistance = 0L

        for (steps in segmentSteps) {
            for (step in steps) {
                totalDistance += step.step_distance.toLongOrNull() ?: 0L
                val polylineStr = step.polyline.joinToString(";") {
                    "${it.longitude},${it.latitude}"
                }
                val naviJson = JSONObject()
                step.navi.forEach { (k, v) -> naviJson.put(k, v) }
                mergedSteps.put(
                    JSONObject()
                        .put("waypoint_index", step.waypoint_index)
                        .put("instruction", step.instruction)
                        .put("orientation", step.orientation)
                        .put("road_name", step.road_name)
                        .put("step_distance", step.step_distance)
                        .put("navi", naviJson)
                        .put("polyline", polylineStr)
                )
            }
        }

        val mergedPath = JSONObject()
            .put("distance", totalDistance.toString())
            .put("duration", "0")
            .put("steps", mergedSteps)

        val mergedRoute = JSONObject()
            .put("origin", origin)
            .put("destination", destination)
            .put("paths", JSONArray().put(mergedPath))

        return JSONObject()
            .put("status", "1")
            .put("info", "OK")
            .put("infocode", "10000")
            .put("count", "1")
            .put("route", mergedRoute)
            .toString()
    }

    /**
     * 清除所有网络轨迹缓存（删除 SharedPreferences 中所有 key 以 seg_ 开头的缓存项）
     *
     * @param context 任意 Context，内部会使用 applicationContext
     */
    fun clearCache(context: Context) {
        try {
            val prefs = context.applicationContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit {
                prefs.all.keys
                    .filter { it.startsWith(PREF_KEY_PREFIX) }
                    .forEach { remove(it) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

}
