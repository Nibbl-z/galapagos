package xyz.nibblz.galapagos.screens.history

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.getTimeString
import xyz.nibblz.galapagos.util.percentageToColor
import xyz.nibblz.galapagos.util.secondsToTimeString
import kotlin.time.Instant

class SkyBattleSoloHistory : BaseHistory() {
    override val game = XPInfo.XPSource.SKY_BATTLE_SOLOS

    val stats = SkyBattleStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.skyBattleSoloHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val container = Flow.horizontal(Sizing.fill(100), Sizing.content())
            container.gap(5)
            container.verticalAlignment(Alignment.CENTER)

            container.child(Texture(Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, "textures/sky_battle_solos/${when(it.map) {
                "Air Port" -> "air_port"
                "Candy Land Solos" -> "candy_land_solos"
                "Grasslands Solos" -> "grasslands_solos"
                "Roundabout" -> "roundabout"
                "Sandcastle Solos" -> "sandcastle_solos"
                "Dirt House" -> "dirt_house"
                "Bastion" -> "bastion"
                else -> "roundabout"
            }}.png"),
                0, 0, 200, 60, 200, 60
            ).positioning(Positioning.absolute(0,0)))

            val leftContent = Flow.vertical(Sizing.fill(35), Sizing.content())
            leftContent.padding(Insets.all(5))
            container.child(leftContent)

            leftContent.child(Label(Component.literal(it.map))
                .shadow(true)
            )

            leftContent.child(Label(
                Component.literal("Placed ")
                    .append(when(it.placement) {
                        1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
                        2 -> Component.literal("2nd").withColor(TextColor.GRAY.value)
                        3 -> Component.literal("3rd").withColor(0x9e5b39)
                        else -> Component.literal("${it.placement}th").withColor(TextColor.DARK_GRAY.value)
                    })
                ).shadow(true)
            )

            leftContent.child(Label(
                Component.literal("Survived ${secondsToTimeString(it.timeSurvived)}")
            ))

            val date = Instant.fromEpochSeconds(it.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())

            leftContent.child(Label(Component.literal(
                "${date.month.name.lowercase().replaceFirstChar { char -> char.uppercase() }} ${date.day}, ${date.year}\n${date.getTimeString()}"
            ).withColor(TextColor.GRAY.value)).margins(Insets.top(10)))

            val rightContent = Flow.vertical(Sizing.fill(65), Sizing.content())
            rightContent.padding(Insets.all(5))
            container.child(rightContent)

            val playerStats = it.player
            val gameKills: HashMap<DeathCause, Int> = hashMapOf()
            it.killCauses.forEach { cause ->
                gameKills[cause] = (gameKills[cause] ?: 0) + 1
            }

            rightContent.child(
                Label(
                    with(Component.empty()) {
                        append(Component.literal("${playerStats?.kills} "))
                        append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))

                        if (playerStats?.kills != 0) {
                            append(Component.literal(" (").withColor(TextColor.DARK_GRAY.value))

                            var i = 1
                            gameKills.forEach { (cause, count) ->
                                append(cause.createIconAndCountComponent(true, count))
                                if (i < gameKills.size) append(Component.literal(" "))
                                i++
                            }

                            append(Component.literal(")").withColor(TextColor.DARK_GRAY.value))
                        }

                        append(Component.empty()) // ughhghghgh
                    }
                )
            )

            if (it.deathCause != DeathCause.UNKNOWN) {
                rightContent.child(
                    Label(Component.literal("Died from ").append(it.deathCause.createIconAndLabelComponent()))
                )
            }

            container.surface(Surface.VANILLA_TRANSLUCENT)

            historyContainer.child(container)
        }
    }

    override fun fillOverview(overview: Flow) {
        val mapWinRates: HashMap<String, Double> = hashMapOf()
        val mapsByWinRate = stats.mapData.keys.sortedBy {
            val data = stats.mapData[it]!!
            val wins = data.sumOf { data -> if (data.placement == 1) 1 else 0 }
            val losses = data.sumOf { data -> if (data.placement != 1) 1 else 0 }
            val winRate = wins.toDouble() / (wins + losses).toDouble()
            if (winRate.isInfinite()) { return@sortedBy -1.0 }

            mapWinRates[it] = winRate

            winRate
        }

        val mapKDR: HashMap<String, Double> = hashMapOf()
        val mapsByKDR = stats.mapData.keys.sortedBy {
            val data = stats.mapData[it]!!
            val kills = data.sumOf { data -> data.eliminations }
            val deaths = data.sumOf { data -> if (data.placement != 1) 1 else 0 }
            val kdr = kills.toDouble() / deaths.toDouble()
            if (kdr.isInfinite()) { return@sortedBy -1.0 }

            mapKDR[it] = kdr

            kdr
        }

        if (!mapsByWinRate.isEmpty()) {
            overview.child(
                Label(
                    Component.literal("Best Map (By WLR): ")
                        .append(Component.literal(mapsByWinRate.last()).withStyle(Style.EMPTY.withBold(true)))
                        .append(Component.literal(" - "))
                        .append(
                            Component.literal(
                                "${Galapagos.decimalFormat.format(mapWinRates[mapsByWinRate.last()]!! * 100.0)}%"
                            )
                                .withColor(percentageToColor(mapWinRates[mapsByWinRate.last()]!!))
                        )
                ).shadow(true)
            )

            overview.child(
                Label(
                    Component.literal("Best Map (By KDR): ")
                        .append(Component.literal(mapsByKDR.last()).withStyle(Style.EMPTY.withBold(true)))
                        .append(Component.literal(" - "))
                        .append(Component.literal("${Galapagos.decimalFormat.format(mapKDR[mapsByKDR.last()]!!)}"))
                ).shadow(true)
            )
        }

        if (!stats.kills.isEmpty()) {
            overview.child(
                createCauseGraph(stats.kills, "Kills: ")
                    .margins(Insets.top(5))
            )
        }

        if (!stats.deaths.isEmpty()) {
            overview.child(
                createCauseGraph(stats.deaths, "Deaths: ")
                    .margins(Insets.top(3))
            )
        }
    }

}