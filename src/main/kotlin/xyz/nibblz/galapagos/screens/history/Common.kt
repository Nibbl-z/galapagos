package xyz.nibblz.galapagos.screens.history

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.ui.*
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.getOrdinalSuffix
import xyz.nibblz.galapagos.util.getTimeString
import xyz.nibblz.galapagos.util.percentageToColor
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.forEach
import kotlin.time.Instant

val graphColors: List<Int> = listOf(
    0x77ff6f,
    0x6fef67,
    0x67df5f,
    0x5fcf57,
    0x5bbf4f,
    0x53af47,
    0x4b9f3f,
    0x439337,
    0x3f832f,
    0x37732b,
    0x2f6323,
    0x27531b,
    0x1f4317,
    0x17330f,
    0x13230b,
    0x0b1707
)

fun createCauseGraph(data: HashMap<DeathCause, Int>, label: String): Flow {
    val percents: HashMap<DeathCause, Double> = hashMapOf()
    val sum = data.values.sumOf { it }

    data.forEach { (cause, count) ->
        percents[cause] = (count.toDouble() / sum.toDouble())
    }

    val sorted = percents.entries.sortedByDescending { it.value }
    val mult = graphColors.size / sorted.size

    val graph = Flow.horizontal(Sizing.expand(), Sizing.fixed(10))
    sorted.forEachIndexed { index, (_, percent) ->
        graph.child(
            Box(Sizing.fill((percent * 100).toInt()), Sizing.fill(), ARGB.opaque(graphColors.getOrNull(index * mult) ?: 0xFFFFFF))
        )
    }

    val breakdownComponent = with(Component.empty()) {
        sorted.forEachIndexed { index, (cause, _) ->
            append(cause.createIconComponent(true))
            append(Component.literal(" ${data[cause]} ").withColor(graphColors.getOrNull(index * mult) ?: 0xFFFFFF).withStyle(Style.EMPTY.withHoverEvent(
                HoverEvent.ShowText(Component.literal(cause.label))
            )))
        }

        append(Component.empty()) // goog
    }

    val root = Flow.vertical(Sizing.fill(), Sizing.content())
        .child(Flow.horizontal(Sizing.fill(), Sizing.fixed(10))
            .child(Label(Component.literal(label)).shadow(true).horizontalSizing(Sizing.fill(15)))
            .child(graph))
        .child(Label(breakdownComponent).shadow(true))
        .gap(2)


    return root
}

class GameCard(
    bgTexture: String? = null,
    mapName: String? = null,
    leftSize: Int = 50,
    rightSize: Int = 50
) {
    val container: Flow = Flow.horizontal(Sizing.fill(100), Sizing.content())
    val left: Flow
    val right: Flow
    
    init {
        container.gap(5)
        container.verticalAlignment(Alignment.CENTER)

        if (bgTexture != null) {
            container.child(Texture(
                Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, bgTexture),
            0, 0, 200, 60, 200, 60)
                .positioning(Positioning.absolute(0,0)))
        }

        left = Flow.vertical(Sizing.fill(leftSize), Sizing.content())
        left.padding(Insets.all(5))
        container.child(left)

        right = Flow.vertical(Sizing.fill(rightSize), Sizing.content())
        right.padding(Insets.all(5))
        container.child(right)


        if (mapName != null) left.child(Label(Component.literal(mapName).withStyle(Style.EMPTY.withBold(true))).shadow(true))

        container.surface(Surface.VANILLA_TRANSLUCENT)
    }

    fun addTimeLabel(timestamp: Long) {
        val date = Instant.fromEpochSeconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault())

        left.child(Label(Component.literal(
            "${date.month.name.lowercase().replaceFirstChar { char -> char.uppercase() }} ${date.day}, ${date.year}\n${date.getTimeString()}"
        ).withColor(TextColor.GRAY.value)).margins(Insets.top(10)))
    }

    fun addKDA(kills: Int? = null, deaths: Int? = null, assists: Int? = null) {
        right.child(Label(Component.empty().also {
            if (kills != null) {
                it.append(Component.literal("$kills "))
                it.append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))
                it.append(Component.literal(" "))
            }

            if (deaths != null) {
                it.append(Component.literal("$deaths "))
                it.append(Glyphs.getGlyphComponent("_fonts/icon/skull_small.png"))
                it.append(Component.literal(" "))
            }

            if (assists != null) {
                it.append(Component.literal("$assists "))
                it.append(Glyphs.getGlyphComponent("_fonts/icon/assists.png"))
            }
        }))
    }

    fun addIndividualScore(score: Int, placement: Int) {
        right.child(Label(
            Component.literal("$score ")
                .append(Glyphs.getGlyphComponent("_fonts/icon/score_point.png"))
                .append(Component.literal(" - ").withColor(TextColor.DARK_GRAY.value))
                .append(getPlacementComponent(placement))
        ))
    }

    fun addPlacement(placement: Int) {
        right.child(Label(
            Component.literal("Placed ").append(getPlacementComponent(placement))
        ))
    }

    fun getPlacementComponent(placement: Int): Component = when(placement) {
        1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
        2 -> Component.literal("2nd").withColor(0x95879c).withStyle(Style.EMPTY.withBold(true))
        3 -> Component.literal("3rd").withColor(0xe69840).withStyle(Style.EMPTY.withBold(true))
        else -> Component.literal("${placement}${getOrdinalSuffix(placement)}").withColor(TextColor.WHITE.value)
    }
}

sealed interface DataPoint {
    val win: Boolean
}

sealed interface PVPDataPoint : DataPoint {
    val kills: Int
    val deaths: Int
}

data class BasicDataPoint(
    override val win: Boolean
) : DataPoint

data class BasicPVPDataPoint(
    override val kills: Int,
    override val deaths: Int,
    override val win: Boolean
) : PVPDataPoint

enum class RateDataType {
    PERCENT {
        override fun getRate(one: Int, two: Int): Double {
            Galapagos.logger.info("${one.toDouble() / (one + two).toDouble()}")
            return one.toDouble() / (one + two).toDouble()
        }

        override fun getComponent(value: Double): Component =
            Component.literal(
                "${Galapagos.decimalFormat.format(value * 100.0)}%"
            ).withColor(percentageToColor(value))
    },
    RATIO {
        override fun getRate(one: Int, two: Int): Double =
            one.toDouble() / two.toDouble()

        override fun getComponent(value: Double): Component =
            Component.literal("${Galapagos.decimalFormat.format(value)}")
    };

    abstract fun getRate(one: Int, two: Int): Double
    abstract fun getComponent(value: Double): Component
}

fun <T> Map<T, List<DataPoint>>.mapWinRateData() =
    mapValuesTo(HashMap()) { (_, data) ->
        val wins = data.sumOf { if (it.win) 1 else 0 }
        val losses = data.sumOf { if (!it.win) 1 else 0 }

        wins to losses
    }

fun <T> Map<T, List<PVPDataPoint>>.mapKDRData() =
    mapValuesTo(HashMap()) { (_, data) ->
        val kills = data.sumOf { it.kills }
        val deaths = data.sumOf { it.deaths }

        kills to deaths
    }

class RateData<T>(
    map: HashMap<T, Pair<Int, Int>>,
    val type: RateDataType,
    val keyToComponent: ((T) -> Component)? = null,
) {
    init {
        Galapagos.logger.info("RateData received ${map.size} entries: $map")
    }

    val rates: HashMap<T, Double> = hashMapOf()
    val sortedRates: List<T> = map.keys.map {
        val rate = type.getRate(map[it]!!.first, map[it]!!.second)
        if (rate.isInfinite() || rate.isNaN()) { return@map it to -1.0 }

        rates[it] = rate

        it to rate
    }.sortedBy { it.second }.map { it.first }

    fun createBestDataPointLabel(flow: Flow, key: String, value: String) {
        if (sortedRates.isEmpty()) return
        if (rates.isEmpty()) return

        flow.child(Label(
            Component.literal("Best $key (By $value): ")
                .append(if (keyToComponent != null) keyToComponent(sortedRates.last()) else Component.literal(sortedRates.last().toString()).withStyle(Style.EMPTY.withBold(true)))
                .append(Component.literal(" - "))
                .append(type.getComponent(rates[sortedRates.last()]!!))
        ).shadow(true))
    }
}

