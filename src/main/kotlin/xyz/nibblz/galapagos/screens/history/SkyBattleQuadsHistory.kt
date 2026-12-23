package xyz.nibblz.galapagos.screens.history

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.Alignment
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Insets
import xyz.nibblz.galapagos.ui.Label
import xyz.nibblz.galapagos.ui.Sizing
import xyz.nibblz.galapagos.ui.Surface
import xyz.nibblz.galapagos.ui.margins
import xyz.nibblz.galapagos.ui.surface
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.getOrdinalSuffix
import xyz.nibblz.galapagos.util.getTimeString
import xyz.nibblz.galapagos.util.secondsToTimeString
import kotlin.time.Instant

class SkyBattleQuadsHistory : BaseHistory() {
    override val game = XPInfo.XPSource.SKY_BATTLE_QUADS

    val stats = SkyBattleStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.skyBattleQuadsHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val gameKills: HashMap<DeathCause, Int> = hashMapOf()
            it.killCauses.forEach { cause ->
                gameKills[cause] = (gameKills[cause] ?: 0) + 1
            }

            val container = Flow.horizontal(Sizing.fill(100), Sizing.content())
            container.gap(5)
            container.verticalAlignment(Alignment.CENTER)

            // todo: map banners

            val leftContent = Flow.vertical(Sizing.fill(35), Sizing.content())
            leftContent.padding(Insets.all(5))
            container.child(leftContent)

            leftContent.child(Label(Component.literal(it.map))
                .shadow(true)
            )

            leftContent.child(Label(
                Component.literal("Placed ")
                    .append(when(it.survivalPlacement) {
                        1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
                        2 -> Component.literal("2nd").withColor(TextColor.GRAY.value)
                        3 -> Component.literal("3rd").withColor(0x9e5b39)
                        else -> Component.literal("${it.survivalPlacement}${getOrdinalSuffix(it.survivalPlacement)}").withColor(TextColor.DARK_GRAY.value)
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

            rightContent.child(
                Label(
                    with(Component.empty()) {
                        append(Component.literal("${it.kills} "))
                        append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))

                        if (it.kills != 0) {
                            append(Component.literal(" (").withColor(TextColor.DARK_GRAY.value))

                            var i = 1
                            gameKills.forEach { (cause, count) ->
                                append(cause.createIconAndCountComponent(true, count))
                                if (i < gameKills.size) append(Component.literal(" "))
                                i++
                            }

                            append(Component.literal(")").withColor(TextColor.DARK_GRAY.value))
                        }

                        append(" ${it.assists} ")
                        append(Glyphs.getGlyphComponent("_fonts/icon/assists.png"))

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
        fillSkyBattleOverview(overview, stats)
    }

}