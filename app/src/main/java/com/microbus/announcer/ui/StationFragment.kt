package com.microbus.announcer.ui

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.preference.PreferenceManager
import com.microbus.announcer.R
import com.microbus.announcer.ScrollEventBus
import com.microbus.announcer.Utils
import com.microbus.announcer.bean.Line
import com.microbus.announcer.bean.Station
import com.microbus.announcer.database.LineDatabaseHelper
import com.microbus.announcer.database.StationDatabaseHelper
import com.microbus.announcer.ui.compose.NavHelpBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds


class StationFragment : Fragment() {

    private lateinit var stationDatabaseHelper: StationDatabaseHelper
    private lateinit var lineDatabaseHelper: LineDatabaseHelper
    private lateinit var utils: Utils

    private var searchText by mutableStateOf("")
    private var refreshKey by mutableIntStateOf(0)

    // 是否为 ViewPager2 当前展示的页（非当前页时不滚动）
    private var isCurrentPage by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        isCurrentPage = true
    }

    override fun onPause() {
        super.onPause()
        isCurrentPage = false
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ) = content {

        //获取数据库与工具类
        stationDatabaseHelper = StationDatabaseHelper.getInstance(requireContext())
        lineDatabaseHelper = LineDatabaseHelper.getInstance(requireContext())
        utils = Utils(requireContext())

        StationScreen()
    }


    @Composable
    private fun StationScreen() {
        val listState = rememberLazyListState()
        val hapticFeedback = LocalHapticFeedback.current

        //根据搜索关键词加载站点与路线数据
        val stations = remember(searchText, refreshKey) {
            stationDatabaseHelper.queryByKey(searchText)
        }
        val lines = remember(searchText, refreshKey) {
            lineDatabaseHelper.queryByKey(searchText).sortedWith(utils.getDefaultLineComparator())
        }

        //下拉刷新的状态
        var refreshing by remember { mutableStateOf(false) }

        //是否显示站点卡片下方的线路名（跟随系统设置开关）
        val prefs = remember { PreferenceManager.getDefaultSharedPreferences(requireContext()) }
        var showStationLineNames by remember {
            mutableStateOf(utils.getIsShowStationLineNames())
        }
        DisposableEffect(prefs) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == "showStationLineNames") {
                    showStationLineNames = utils.getIsShowStationLineNames()
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }

        //自定义主题：仅覆盖文本样式使用 galano 字体，保留继承的配色
        val customTextStyles = remember { utils.buildGalanoTextStyles() }

        //订阅滚动到顶部事件（直接在组合作用域收集，以保证拥有 MonotonicFrameClock）
        LaunchedEffect(Unit) {
            ScrollEventBus.subscribeToAction(ScrollEventBus.stationListScrollToTopActionName)
                .collect {
                    listState.animateScrollToItem(0)
                }
        }

        //用 MiuixTheme 覆盖主题文本样式为 galano 字体（保留继承配色）
        MiuixTheme(textStyles = customTextStyles) {
            Scaffold(
                topBar = {
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        SmallTopAppBar(
                            title = getString(R.string.nav_station),
                            navigationIcon = {
                                IconButton(onClick = {
                                    val intent = Intent()
                                        .setAction(utils.backHomeName)
                                    LocalBroadcastManager.getInstance(requireContext())
                                        .sendBroadcast(intent)
                                }) {
                                    Icon(MiuixIcons.Home, contentDescription = "返回主控")
                                }
                            },
                            actions = {
                                NavHelpBox(
                                    listOf(
                                        "轻触站点：试听报站",
                                        "长按站点：编辑站点",
                                    )
                                )
                            }
                        )

                        SearchBar(
                            expanded = false,
                            onExpandedChange = { },
                            inputField = {
                                InputField(
                                    query = searchText,
                                    expanded = false,
                                    onExpandedChange = { },
                                    label = "通过 站点ID 或 中英文名 搜索",
                                    onQueryChange = {
                                        searchText = it
                                        if (searchText == "") {
                                            refreshKey++
                                        }
                                    },
                                    onSearch = {
                                        searchText = it
                                        refreshKey++
                                    },
                                )
                            }
                        ) {
                        }
                    }
                },
                content = { paddingValues ->
                    PullToRefresh(
                        isRefreshing = refreshing,
                        onRefresh = {
                            refreshing = true
                            refreshKey++
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            utils.showMsg("刷新成功")
                            refreshing = false
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = paddingValues.calculateTopPadding())
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {

                            LazyColumnScrollbar(
                                state = listState,
                                settings = ScrollbarSettings.Default.copy(
                                    thumbSelectedColor = MiuixTheme.colorScheme.primary
                                )
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 4.dp,
                                        bottom = 96.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "header") {
                                        StationHeaderCard(count = stations.size)
                                    }
                                    itemsIndexed(
                                        items = stations,
                                        key = { _, it -> it.id ?: Int.MIN_VALUE }
                                    ) { index, station ->
                                        StationItemCard(
                                            station = station,
                                            lines = lines,
                                            listState = listState,
                                            itemIndex = index + 1,
                                            fragmentActive = isCurrentPage,
                                            showLineNames = showStationLineNames,
                                            onClick = {
                                                if (station.id == null || station.id!! <= 0) {
                                                    return@StationItemCard
                                                }
                                                val intent = Intent()
                                                    .setAction(utils.tryListeningAnActionName)
                                                    .putExtra(
                                                        "format",
                                                        "<mscn${station.id}>|<msen${station.id}>"
                                                    )
                                                LocalBroadcastManager.getInstance(requireContext())
                                                    .sendBroadcast(intent)
                                            },
                                            onLongClick = {
                                                utils.showStationDialog(
                                                    requireActivity(),
                                                    "update",
                                                    stationDatabaseHelper.queryById(
                                                        station.id ?: -1
                                                    )
                                                        .first(),
                                                    onAddDone = { refreshKey++ },
                                                    onDelDone = { refreshKey++ }
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            //添加站点悬浮按钮
                            FloatingToolbar(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .imePadding()
                                    .padding(end = 8.dp, bottom = utils.getBottom().dp),
                                color = MiuixTheme.colorScheme.secondary
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TooltipBox(text = getString(R.string.add_line)) {
                                        IconButton(onClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            addStation()
                                        }) {
                                            Icon(
                                                MiuixIcons.Add,
                                                contentDescription = getString(R.string.add_station)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    @Composable
    private fun StationHeaderCard(count: Int) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "查找到站点 $count 个",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    @Composable
    private fun StationItemCard(
        station: Station,
        lines: List<Line>,
        listState: LazyListState,
        itemIndex: Int,
        fragmentActive: Boolean,
        showLineNames: Boolean,
        onClick: () -> Unit,
        onLongClick: () -> Unit
    ) {
        val lineNameList = remember(station, lines) {
            buildLinesForStation(station, lines)
        }

        // 卡片是否处于列表可视范围内
        val isVisible by remember {
            derivedStateOf {
                listState.layoutInfo.visibleItemsInfo.any { it.index == itemIndex }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            colors = CardDefaults.defaultColors(
                                color = MiuixTheme.colorScheme.secondary
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
//                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text((station.id ?: "").toString(), fontSize = 16.sp)
                                Text(station.type, fontSize = 16.sp)
                            }
                        }

                        Text(
                            text = station.cnName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (station.enName.isNotBlank()) {
                            BoxWithConstraints(
                                modifier = Modifier.weight(1f)
                            ) {
                                val scrollState = rememberScrollState()
                                val density = LocalDensity.current
                                val containerWidth = with(density) { maxWidth.roundToPx() }
                                var textWidth by remember { mutableIntStateOf(0) }

                                // 仅当前页且可视范围内、文本超出容器宽度时，自动横向滚动（跑马灯）
                                // 匀速滚动：按固定速度换算时长，各站点速度一致
                                val speedPxPerMs = 0.1f // 0.05px/ms = 50px/秒
                                LaunchedEffect(
                                    fragmentActive,
                                    isVisible,
                                    textWidth,
                                    containerWidth
                                ) {
                                    if (fragmentActive && isVisible && textWidth > containerWidth) {
                                        val scrollRange =
                                            (textWidth - containerWidth).coerceAtLeast(0)
                                        val durationMillis =
                                            (scrollRange / speedPxPerMs).roundToInt()
                                        while (isActive) {
                                            Log.d("scrollStationName", station.cnName)
                                            scrollState.scrollTo(0)
                                            delay(1000.milliseconds)
                                            scrollState.animateScrollTo(
                                                scrollRange,
                                                animationSpec = tween(
                                                    durationMillis = durationMillis,
                                                    easing = LinearEasing
                                                )
                                            )
                                            delay(1500.milliseconds)
                                        }
                                    } else {
                                        // 非当前页或不可见时回到起点，避免无谓滚动
                                        scrollState.scrollTo(0)
                                    }
                                }

                                Box(modifier = Modifier.horizontalScroll(scrollState)) {
                                    Text(
                                        text = " ${station.enName}",
                                        fontSize = 18.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        onTextLayout = { result ->
                                            textWidth = result.size.width
                                        }
                                    )
                                }
                            }
                        }


                    }

                    // 跟随开关显示
                    if (lineNameList.isNotEmpty() && showLineNames) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(lineNameList) { lineName ->
//                                Card(
//                                    colors = CardDefaults.defaultColors(
//                                        color = MiuixTheme.colorScheme.secondary
//                                    )
//                                ) {
                                Text(
                                    text = lineName,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                        vertical = 4.dp
                                    ),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,

                                    )
//                                }
                            }
                        }
                    }
                }
            }
        }
    }


    /**
     * 计算站点对应的路线名称列表
     */
    private fun buildLinesForStation(station: Station, lines: List<Line>): List<String> {
        val lineNameList = ArrayList<String>()
        for ((_, name, upLineStation, downLineStation) in lines) {
            val lineStationIndexStrSet = HashSet<String>()
            lineStationIndexStrSet.addAll(upLineStation.split(' '))
            lineStationIndexStrSet.addAll(downLineStation.split(' '))
            for (stationId in lineStationIndexStrSet) {
                if (stationId == station.id.toString()) {
                    lineNameList.add(name)
                }
            }
        }
        return lineNameList
    }

    private fun addStation() {
        utils.showStationDialog(requireActivity(), "new", onAddDone = {
            refreshKey++
        })
    }

}