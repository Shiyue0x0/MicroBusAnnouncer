package com.microbus.announcer.database

import android.util.LruCache
import com.microbus.announcer.bean.Station

object CloudStationCache {

    // 容量：按条目数计。根据业务调整（如 100 条）
    private const val MAX_SIZE = Int.MAX_VALUE

    private val cache = object : LruCache<String, Station>(MAX_SIZE) {
        // 默认按条目数计数。若想按内存字节数控制，重写 sizeOf：
        // override fun sizeOf(key: String, value: Station): Int {
        //     return 1 // 或估算对象内存占用
        // }
    }

    /** 写入缓存，key 取 station.cloudId */
    fun put(station: Station) {
        cache.put(station.cloudId, station)
    }

    /** 读取缓存 */
    fun get(cloudId: String): Station? = cache.get(cloudId)

    /** 判断是否存在 */
    fun contains(cloudId: String): Boolean = cache.get(cloudId) != null

    /** 移除单个 */
    fun remove(cloudId: String) {
        cache.remove(cloudId)
    }

    /** 清空全部 */
    fun clear() {
        cache.evictAll()
    }

    /** 批量写入（可选） */
    fun putAll(stations: Collection<Station>) {
        stations.forEach { cache.put(it.cloudId, it) }
    }

    /** 当前缓存条目数（调试用） */
    fun size(): Int = cache.size()

    /**
     * 获取当前所有缓存的 Station。
     * 通过 snapshot() 拿到快照，避免在遍历时缓存被其他线程修改。
     */
    fun getAll(): List<Station> {
        val snapshot: Map<String, Station> = cache.snapshot()
        return snapshot.values.toList()
    }
}