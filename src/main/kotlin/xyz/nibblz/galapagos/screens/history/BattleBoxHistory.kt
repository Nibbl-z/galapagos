package xyz.nibblz.galapagos.screens.history

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.getTimeString
import xyz.nibblz.galapagos.util.mcciTextureComponent
import kotlin.time.Instant

class BattleBoxHistory : BaseHistory() {
    override val game = XPInfo.XPSource.BATTLE_BOX_QUADS

    val stats = BattleBoxStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.battleBoxHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val container = Flow.horizontal(Sizing.fill(100), Sizing.content())
            container.gap(5)
            container.verticalAlignment(Alignment.CENTER)

            container.child(Texture(Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, "textures/battle_box/${when(it.map) {
                "Canal" -> "canal"
                "Paint Factory" -> "paint_factory"
                "Train Station" -> "train_station"
                "Gold Mine" -> "gold_mine"
                "Pipes" -> "pipes"
                "Haunted House" -> "haunted_house"
                "Slay" -> "slay"
                "Watermill" -> "watermill"
                "Ships" -> "ships"
                "Prison" -> "prison"
                "Villa" -> "villa"
                "Pumpkin Patch" -> "pumpkin_patch"
                "Spa" -> "spa"
                "Courtyard" -> "courtyard"
                "Foundry" -> "foundry"
                "Classic" -> "classic"
                "Rig" -> "rig"
                "Spaceship" -> "spaceship"
                "Trenches" -> "trenches"
                "Graffiti" -> "graffiti"
                "Dojo" -> "dojo"
                "Forts" -> "forts"
                "Santa's Slay" -> "santas_slay"
                "Ice Fishing" -> "ice_fishing"
                else -> "canal"
            }}.png"),
                0, 0, 200, 60, 200, 60
            ).positioning(Positioning.absolute(0,0)))

            val leftContent = Flow.vertical(Sizing.fill(50), Sizing.content())
            leftContent.padding(Insets.all(5))
            container.child(leftContent)

            leftContent.child(Label(Component.literal(it.map))
                .shadow(true)
            )

            var roundsComponent = Component.empty()

            repeat(3) { i ->
                val round = it.rounds.getOrNull(i)

                roundsComponent = roundsComponent
                    .append(Component.literal("[").withColor(TextColor.DARK_GRAY.value))
                    .append(Component.literal(round?.scoreboardLetter?.toString() ?: "?").withColor(round?.color ?: TextColor.GRAY.value))
                    .append(Component.literal("] ").withColor(TextColor.DARK_GRAY.value))
            }

            val teamPlacement = GameStateHandler.GameState.BattleBox.teamPlacement(it)
            roundsComponent = roundsComponent.append(Component.literal("- ").withColor(TextColor.DARK_GRAY.value))
            roundsComponent = roundsComponent.append(when(teamPlacement) {
                1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
                2 -> Component.literal("2nd").withColor(TextColor.GRAY.value)
                3 -> Component.literal("3rd").withColor(0x9e5b39)
                4 -> Component.literal("4th").withColor(TextColor.DARK_GRAY.value)
                else -> Component.literal("?th").withColor(TextColor.DARK_GRAY.value)
            })

            leftContent.child(Label(roundsComponent)
                .shadow(true)
            )

            val date = Instant.fromEpochSeconds(it.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())

            leftContent.child(Label(Component.literal(
                "${date.month.name.lowercase().replaceFirstChar { char -> char.uppercase() }} ${date.day}, ${date.year}\n${date.getTimeString()}"
            ).withColor(TextColor.GRAY.value)).margins(Insets.top(10)))

            val rightContent = Flow.vertical(Sizing.fill(50), Sizing.content())
            rightContent.padding(Insets.all(5))
            container.child(rightContent)

            rightContent.child(
                Label(
                    Component.literal("Kit: ")
                        .append(mcciTextureComponent(it.kit?.bbSprite() ?: ""))
                        .append(Component.literal(" ${it.kit?.label}")
                            .withStyle(Style.EMPTY.withBold(true).withColor(it.kit?.bbColor ?: 0xffffff))
                        )
                ).shadow(true)
            )

            val playerStats = it.player

            rightContent.child(
                Label(
                    Component.literal("${playerStats?.kills} ")
                        .append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))
                        .append(Component.literal(" ${playerStats?.deaths} "))
                        .append(Glyphs.getGlyphComponent("_fonts/icon/skull_small.png"))
                        .append(Component.literal(" ${playerStats?.assists} "))
                        .append(Glyphs.getGlyphComponent("_fonts/icon/assists.png"))
                )
            )

            val indivPlacement = it.getPlacement(true)

            rightContent.child(
                Label(
                    Component.literal("${playerStats?.score} ")
                        .append(Glyphs.getGlyphComponent("_fonts/icon/score_point.png"))
                        .append(Component.literal(" - ").withColor(TextColor.DARK_GRAY.value))
                        .append(when(indivPlacement) {
                            1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
                            2 -> Component.literal("2nd").withColor(0x95879c).withStyle(Style.EMPTY.withBold(true))
                            3 -> Component.literal("3rd").withColor(0xe69840).withStyle(Style.EMPTY.withBold(true))
                            else -> Component.literal("${indivPlacement}th").withColor(TextColor.WHITE.value)
                        })
                )
            )

            container.surface(Surface.VANILLA_TRANSLUCENT)

            historyContainer.child(container)
        }
    }

    override fun fillOverview(overview: Flow) {
        fillBattleBoxOverview(overview, stats)
    }
}