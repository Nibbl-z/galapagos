package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.util.ARGB
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.Alignment
import xyz.nibblz.galapagos.ui.Box
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Insets
import xyz.nibblz.galapagos.ui.Label
import xyz.nibblz.galapagos.ui.Sizing
import xyz.nibblz.galapagos.ui.margins
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.formatTickString
import xyz.nibblz.galapagos.util.getOrdinalSuffix

class ParkourWarriorSurvivorHistory : BaseHistory() {
    override val game: XPInfo.XPSource = XPInfo.XPSource.PW_SURVIVAL

    val leapReachStats: HashMap<Int, Int> = hashMapOf()
    var totalEliminations: Int = 0
    var totalObstacles: Int = 0

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.parkourWarriorSurvivorHistory.forEach {
            leapReachStats[it.leapPlacements.size] = (leapReachStats[it.leapPlacements.size] ?: 0) + 1
            totalEliminations += it.playersEliminated
            totalObstacles += it.obstaclesCompleted


            val card = GameCard(
                "textures/parkour_warrior_survivor/${when(it.leapPlacements.size) {
                    8, 7 -> "throne"
                    else -> "leap"
                }}.png",
                null,
                50,
                50
            )

            val gameOutcome = when(it.leapPlacements.size) {
                8 -> "Won the Final Duel!"
                7 -> "Made it to the Final Duel"
                else -> "Made it to Leap ${it.leapPlacements.size + 1}"
            }

            card.left.child(Label(
                Component.literal(gameOutcome).withColor(when(it.leapPlacements.size) {
                    8 -> TextColor.GOLD
                    7 -> TextColor.GREEN
                    else -> TextColor.WHITE
                })
            ).shadow(true))

            card.left.child(Label(
                Component.literal("Obstacles Completed: ${it.obstaclesCompleted}")
            ).shadow(true))

            card.left.child(Label(
                Component.literal("Players Eliminated: ${it.playersEliminated}")
            ).shadow(true))

            card.addTimeLabel(it.timestamp)

            it.leapPlacements.forEachIndexed { leap, placement ->
                card.right.child(Label(
                    Component.literal("Leap ${leap + 1}: ")
                        .append(Component.literal("$placement${getOrdinalSuffix(placement)}").withColor(when(placement) {
                            1 -> TextColor.GOLD
                            2, 3, 4, 5 -> TextColor.GREEN
                            else -> TextColor.YELLOW
                        }))
                        .append(Component.literal(" (${formatTickString(it.leapCompletionTimes.getOrNull(leap) ?: 0)})"))
                ))
            }

            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        overview.child(Label(Component.empty().also {
            it.append(Component.literal("Total Eliminations: "))
            it.append(Component.literal("$totalEliminations ").withStyle(Style.EMPTY.withBold(true)))
            it.append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))
            it.append(Component.literal(" (Avg. per game: "))
            it.append(Component.literal("${Galapagos.decimalFormat.format(totalEliminations.toDouble() / Galapagos.save.parkourWarriorSurvivorHistory.size.toDouble())} ").withStyle(Style.EMPTY.withBold(true)))
            it.append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))
            it.append(Component.literal(")"))
        }))

        overview.child(Label(Component.empty().also {
            it.append(Component.literal("Total Obstacles: "))
            it.append(Component.literal("$totalObstacles ").withStyle(Style.EMPTY.withBold(true)))
            it.append(Glyphs.getGlyphComponent("_fonts/icon/flag.png"))
            it.append(Component.literal(" (Avg. per game: "))
            it.append(Component.literal("${Galapagos.decimalFormat.format(totalObstacles.toDouble() / Galapagos.save.parkourWarriorSurvivorHistory.size.toDouble())} ").withStyle(Style.EMPTY.withBold(true)))
            it.append(Glyphs.getGlyphComponent("_fonts/icon/flag.png"))
            it.append(Component.literal(")"))
        }))


        overview.child(Label(Component.literal("Final Leap Reached:")).shadow(true))

        val graphHolder = Flow.horizontal(Sizing.content(), Sizing.fill()).horizontalAlignment(Alignment.CENTER)
        val highestLeapCount = leapReachStats.maxOf { it.value }

        repeat(8) {
            val totalHeight = 45
            val barHeight =
            if (leapReachStats[it] == null || leapReachStats[it] == 0) {
                1
            } else {
                (((leapReachStats[it]!!).toDouble() / highestLeapCount.toDouble()) * totalHeight).toInt()
            }

            val negativeHeight = (totalHeight - barHeight)

            graphHolder.child(
                Flow.vertical(Sizing.content(), Sizing.content())
                    .horizontalAlignment(Alignment.CENTER)
                    .child(Label(Component.literal("${it + 1}")).shadow(true))
                    .child(Box(Sizing.fixed(30), Sizing.fixed(negativeHeight), ARGB.color(0, 0)))
                    .child(Box(Sizing.fixed(30), Sizing.fixed(barHeight), ARGB.opaque(graphColors[it])).margins(Insets.bottom(-10)))
                    .child(Label(Component.literal("%,d".format(leapReachStats[it] ?: 0))).shadow(true))
            )
        }

        graphHolder.gap(4)

        overview.child(graphHolder)
    }
}