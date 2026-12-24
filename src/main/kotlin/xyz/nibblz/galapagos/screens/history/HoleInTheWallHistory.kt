package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Label
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.percentageToColor
import xyz.nibblz.galapagos.util.secondsToTimeString
import kotlin.math.max

class HoleInTheWallHistory : BaseHistory() {
    override val game: XPInfo.XPSource = XPInfo.XPSource.HOLE_IN_THE_WALL

    val mapData: HashMap<String, MutableList<BasicDataPoint>> = hashMapOf()
    var ties: Int = 0
    var wallsDodged: Int = 0
    var timeSurvived: Int = 0
    var bestTie: Int = 0

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.hitwHistory.sortedByDescending { it.timestamp }.forEach {
            val card = GameCard("textures/hole_in_the_wall/${when(it.map) {
                "Beach" -> "beach"
                "Classic" -> "classic"
                "Highrise" -> "highrise"
                "Medieval" -> "medieval"
                "Fishbowl" -> "fishbowl"
                "Ice Palace" -> "ice_palace"
                "Labwallatory" -> "labwallatory"
                "Dojo" -> "dojo"
                "Rink" -> "rink"
                else -> "beach"
            }}.png", it.map, 50, 50)

            mapData.putIfAbsent(it.map, mutableListOf())
            mapData[it.map]?.add(BasicDataPoint(
                it.getPlacement(false) == 1
            ))

            wallsDodged += it.wallsSurvived
            timeSurvived += it.timeSurvived

            card.addIndividualScore(it.score, it.getPlacement(false), side = card.left)

            if (it.getPlacement(false) == 1) {
                val totalWinnerCount = it.players.count { player -> player.score == it.score }
                if (totalWinnerCount > 1) {
                    ties++
                    bestTie = max(bestTie, totalWinnerCount)
                    card.left.child(Label(
                        Component.literal("$totalWinnerCount-way tie!").withColor(TextColor.GOLD).withStyle(Style.EMPTY.withItalic(true))
                    ).shadow(true))
                }
            }

            card.addTimeLabel(it.timestamp)

            card.right.child(Label(
                Component.literal("Time Survived: ${secondsToTimeString(it.timeSurvived)}")
            ).shadow(true))

            card.right.child(Label(
                Component.literal("Walls Dodged: ${it.wallsSurvived}")
            ).shadow(true))

            card.right.child(Label(
                Component.literal("Wall Types:").withStyle(Style.EMPTY.withBold(true))
            ))

            it.wallTypes.forEach { type ->
                card.right.child(Label(
                    Component.literal("• ${type.label}"))
                )
            }

            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        val mapWinRateData = RateData(mapData.mapWinRateData(), RateDataType.PERCENT)
        mapWinRateData.createBestDataPointLabel(overview, "Map", "WLR")

        overview.child(Label(Component.literal("Ties: ${"%,d".format(ties)}").apply {
            if (ties > 0) {
                append(Component.literal(" (Best Tie: ").withColor(TextColor.GRAY))
                append(Component.literal("$bestTie-way").withColor(TextColor.GOLD))
                append(Component.literal(")").withColor(TextColor.GRAY))
            }
        }).shadow(true))
        overview.child(Label(Component.literal("Tie Rate: ").append(
            Component.literal(
                "${Galapagos.decimalFormat.format((ties.toDouble() / Galapagos.save.hitwHistory.size) * 100.0)}%"
            ).withColor(percentageToColor(ties.toDouble() / Galapagos.save.hitwHistory.size))
        )).shadow(true))

        overview.child(Label(Component.empty().apply {
            append(Component.literal("Total Walls Dodged: "))
            append(Component.literal("$wallsDodged ").withStyle(Style.EMPTY.withBold(true)))
            append(Glyphs.getGlyphComponent("_fonts/icon/game_icons/game_hole_in_the_wall_small.png"))
            append(Component.literal(" (Avg. per game: "))
            append(Component.literal("${Galapagos.decimalFormat.format(wallsDodged.toDouble() / Galapagos.save.hitwHistory.size.toDouble())} ").withStyle(Style.EMPTY.withBold(true)))
            append(Glyphs.getGlyphComponent("_fonts/icon/game_icons/game_hole_in_the_wall_small.png"))
            append(Component.literal(")"))
        }).shadow(true))

        overview.child(Label(Component.empty().apply {
            append(Component.literal("Avg. Time Survived per game: "))
            append(Component.literal("${secondsToTimeString(timeSurvived / Galapagos.save.hitwHistory.size)} ").withStyle(Style.EMPTY.withBold(true)))
            append(Glyphs.getGlyphComponent("_fonts/icon/time.png"))
        }).shadow(true))
    }
}