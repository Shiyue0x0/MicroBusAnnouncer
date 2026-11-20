package com.microbus.announcer.service

import android.util.LruCache
import com.microbus.announcer.bean.Station

object CloudStationCache {

    private const val MAX_SIZE = Int.MAX_VALUE

    // cloudId -> (busLineId -> Station)
    private val cache = LruCache<String, MutableMap<String, Station>>(MAX_SIZE)

    /** 写入缓存：同一 cloudId 下按 busLineId 区分子站，不会互相覆盖 */
    fun put(station: Station, busLineId: String) {
        val subMap = cache.get(station.cloudId)
        if (subMap != null) {
            subMap[busLineId] = station
        } else {
            cache.put(station.cloudId, mutableMapOf(busLineId to station))
        }
    }

    /** 读取指定线路的子站 */
    fun get(cloudId: String, busLineId: String): Station? =
        cache.get(cloudId)?.get(busLineId)

    /** 判断 cloudId 是否存在（只要有任一子站即存在） */
    fun contains(cloudId: String): Boolean = cache.get(cloudId) != null

    /** 移除某个 cloudId 下指定线路的子站；若该 cloudId 已无子站，则整体移除 */
    fun remove(cloudId: String, busLineId: String) {
        val subMap = cache.get(cloudId) ?: return
        subMap.remove(busLineId)
        if (subMap.isEmpty()) cache.remove(cloudId)
    }

    /** 移除整个 cloudId（所有线路子站） */
    fun remove(cloudId: String) {
        cache.remove(cloudId)
    }

    /** 清空全部 */
    fun clear() {
        cache.evictAll()
    }

    /** 批量写入 */
    fun putAll(stations: Collection<Station>, busLineIdOf: (Station) -> String) {
        stations.forEach { put(it, busLineIdOf(it)) }
    }

    /** 当前 cloudId 条目数（调试用） */
    fun size(): Int = cache.size()

    /** 获取所有子站（扁平化） */
    fun getAll(): List<Station> {
        val snapshot: Map<String, MutableMap<String, Station>> = cache.snapshot()
        return snapshot.values.flatMap { it.values }
    }
}