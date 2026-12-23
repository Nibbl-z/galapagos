package xyz.nibblz.galapagos.screens.history

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.data.game.BATTLE_BOX_ARENA_MAP_DEFAULT_KITS
import xyz.nibblz.galapagos.data.game.BattleBoxArenaCoreKitType
import xyz.nibblz.galapagos.data.game.BattleBoxKit
import xyz.nibblz.galapagos.data.game.bbaKitComponent
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.getTimeString
import kotlin.time.Instant

class BattleBoxArenaHistory : BaseHistory() {
    override val game = XPInfo.XPSource.BATTLE_BOX_ARENA

    val stats = BattleBoxStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.battleBoxArenaHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val container = Flow.horizontal(Sizing.fill(100), Sizing.content())
            container.gap(5)
            container.verticalAlignment(Alignment.CENTER)

            container.child(Texture(Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, "textures/battle_box_arena/${when(it.map) {
                "Cargo" -> "cargo"
                "Cherry Blossom" -> "cherry_blossom"
                "Classic Unboxed" -> "classic_unboxed"
                "Courtyard Unboxed" -> "courtyard_unboxed" // Love!
                "Fusion Core" -> "fusion_core"
                "Gold Mine Unboxed" -> "gold_mine_unboxed"
                "Heater" -> "heater"
                "Penthouse" -> "penthouse"
                "Platform" -> "platform" // Hate.
                "Santorini" -> "santorini"
                "Slay Unboxed" -> "slay_unboxed"
                "Spaceship Unboxed" -> "spaceship_unboxed"
                "Street" -> "street"
                "Train Station Unboxed" -> "train_station_unboxed"
                else -> "courtyard_unboxed"
            }}.png"),
                0, 0, 200, 60, 200, 60
            ).positioning(Positioning.absolute(0,0)))

            val leftContent = Flow.vertical(Sizing.fill(35), Sizing.content())
            leftContent.padding(Insets.all(5))
            container.child(leftContent)

            leftContent.child(Label(Component.literal(it.map))
                .shadow(true)
            )

            val scores = GameStateHandler.GameState.BattleBoxArena.getScores(it)
            val roundsComponent = Component.empty()
                    .append(Component.literal("${scores.first}").withColor(if (scores.first == 5) TextColor.GREEN.value else 0xFFFFFF))
                    .append(Component.literal(" - "))
                    .append(Component.literal("${scores.second}").withColor(if (scores.second == 5) TextColor.RED.value else 0xFFFFFF))
                    .append(Component.literal(" - ").withColor(TextColor.DARK_GRAY.value))
                    .append(
                        if (it.rankPoints != 0) Component.literal("${if (it.rankPoints > 0) "+" else ""}${it.rankPoints}")
                            .withColor(if (it.rankPoints > 0) TextColor.GREEN.value else TextColor.RED.value)
                        else Component.literal("?").withColor(TextColor.GRAY.value)
                    )
                    .append(Component.literal(" RP").withColor(TextColor.GRAY.value))


            leftContent.child(Label(roundsComponent).shadow(true))

            val date = Instant.fromEpochSeconds(it.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())

            leftContent.child(Label(Component.literal(
                "${date.month.name.lowercase().replaceFirstChar { char -> char.uppercase() }} ${date.day}, ${date.year}\n${date.getTimeString()}"
            ).withColor(TextColor.GRAY.value)).margins(Insets.top(10)))

            val rightContent = Flow.vertical(Sizing.fill(65), Sizing.content())
            rightContent.padding(Insets.all(5))
            container.child(rightContent)

            val kits: HashMap<Pair<BattleBoxKit, BattleBoxArenaCoreKitType>, Int> = hashMapOf()

            it.kits.forEach { kit ->
                val type = BATTLE_BOX_ARENA_MAP_DEFAULT_KITS[it.map]?.get(kit.kit) ?: kit.core
                kits[kit.kit to type] = (kits[kit.kit to type] ?: 0) + 1
            }

            val mainKit = kits.entries.maxByOrNull { kit -> kit.value }

            if (mainKit != null) {
                rightContent.child(
                    Label(
                        with(Component.literal("Kit: ")) {
                            append(bbaKitComponent(mainKit.key.first, mainKit.key.second))
                            append(Component.literal(" ${mainKit.key.second.label} ${mainKit.key.first.label}")
                                .withStyle(Style.EMPTY.withColor(mainKit.key.first.bbaColor))
                            )

                            if (kits.size > 1) append(Component.literal("\n + "))

                            kits.forEach { kit ->
                                if (kit != mainKit) append(bbaKitComponent(kit.key.first, kit.key.second).append(Component.literal(" ")))
                            }

                            append(Component.empty())
                        }
                    ).shadow(true)
                )
            }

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
        Galapagos.logger.info(stats.mapData.mapWinRateData().toString())

        fillBattleBoxOverview(overview, stats, true)
    }
}