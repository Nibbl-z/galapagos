package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.Style
import net.minecraft.util.ARGB
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.ui.*
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.forEach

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

class PercentRateData<T> {
    val rates: HashMap<T, Double> = hashMapOf()

    fun byRate(map: HashMap<T, Pair<Int, Int>>) = map.keys.sortedBy {
        val positive = map[it]!!.first
        val negative = map[it]!!.second
        val rate = positive.toDouble() / (positive + negative).toDouble()
        if (rate.isInfinite() || rate.isNaN()) { return@sortedBy -1.0 }

        rates[it] = rate

        rate
    }
}

data class SkyBattleDataPoint(
    val placement: Int,
    var eliminations: Int,
    val timeSurvived: Int
)

data class SkyBattleStats(
    val mapData: HashMap<String, MutableList<SkyBattleDataPoint>> = hashMapOf(),
    val kills: HashMap<DeathCause, Int> = hashMapOf(),
    val deaths: HashMap<DeathCause, Int> = hashMapOf(),
) {
    fun update(
        placement: Int,
        eliminations: Int,
        timeSurvived: Int,
        map: String,
        killCauses: List<DeathCause>,
        deathCause: DeathCause,
    ) {
        val dataPoint = SkyBattleDataPoint(
            placement,
            eliminations,
            timeSurvived
        )

        mapData.putIfAbsent(map, mutableListOf())
        mapData[map]?.add(dataPoint)

        killCauses.forEach { cause -> kills[cause] = (kills[cause] ?: 0) + 1 }
        if (deathCause != DeathCause.UNKNOWN) deaths[deathCause] = (deaths[deathCause] ?: 0) + 1
    }

    fun update(game: GameStateHandler.GameState.SkyBattleQuads) = update(
        game.survivalPlacement,
        game.eliminations,
        game.timeSurvived,
        game.map,
        game.killCauses,
        game.deathCause
    )

    fun update(game: GameStateHandler.GameState.SkyBattleSolo) = update(
        game.placement,
        game.kills,
        game.timeSurvived,
        game.map,
        game.killCauses,
        game.deathCause
    )
}