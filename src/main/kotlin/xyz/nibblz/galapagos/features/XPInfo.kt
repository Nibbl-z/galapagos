package xyz.nibblz.galapagos.features

import com.noxcrew.noxesium.core.mcc.ClientboundMccServerPacket
import com.noxcrew.noxesium.core.mcc.ClientboundMccStatisticPacket
import com.noxcrew.sheeplib.DialogContainer
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.config.Config
import xyz.nibblz.galapagos.data.XPData
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.features.core.game_state_handlers.*
import xyz.nibblz.galapagos.data.StarLevelGame
import xyz.nibblz.galapagos.dialogs.XPInfoDialog
import xyz.nibblz.galapagos.events.ContainerOpenEvent
import xyz.nibblz.galapagos.events.ContainerSetSlotEvent
import xyz.nibblz.galapagos.events.MCCServerEvent
import xyz.nibblz.galapagos.events.MCCStatisticEvent
import xyz.nibblz.galapagos.events.SlotClickEvent
import xyz.nibblz.galapagos.mixin.HudAccessor
import xyz.nibblz.galapagos.screens.history.BattleBoxArenaHistory
import xyz.nibblz.galapagos.screens.history.BattleBoxHistory
import xyz.nibblz.galapagos.screens.history.HoleInTheWallHistory
import xyz.nibblz.galapagos.screens.history.ParkourWarriorSurvivorHistory
import xyz.nibblz.galapagos.screens.history.SkyBattleQuadsHistory
import xyz.nibblz.galapagos.screens.history.SkyBattleSoloHistory
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.Vector2
import xyz.nibblz.galapagos.util.findLore
import xyz.nibblz.galapagos.util.onIsland
import xyz.nibblz.galapagos.util.playMcciSound
import java.util.EnumMap
import kotlin.collections.get
import kotlin.math.roundToInt
import kotlin.reflect.KClass
import kotlin.reflect.full.createInstance
import kotlin.time.Clock
import kotlin.time.Instant

object XPInfo : ConfigurableFeature {
    override val id: String = "xp_info"
    override val name: String = "XP Info"
    override val description: List<Component> = listOf(
        Component.literal("Displays a multitude of different statistics relating to Island XP, including:"),
        Component.literal("- XP Info Window: Displays today's XP, XP of your current game (with the option to view a breakdown of all XP earned today), and progress towards Daily Meter, Weekly Vault, Star Level, Faction Level, and any event-related meters if relevant."),
        Component.literal("- Navigator XP Stats: Displays today's XP, average XP per game from today's stats, and average XP per game from all-time stats under each game in the navigator."),
        Component.literal("- Projected XP: Shows how much XP you'll earn while in-game."),
        Component.literal("Note: Projected XP as of now only supports Battle Box, Battle Box Arena, Sky Battle Solo and Hole in the Wall. Other games will be added in a future update.").withStyle(Style.EMPTY.withItalic(true))
    )
    override val image: Config.ConfigImage = Config.ConfigImage("xp_info.png", 533, 908)

    @Serializable
    enum class XPSource(val serverTypes: List<String>, val lobbyServerType: String, val sprite: String, val label: String, val starLevelGame: StarLevelGame?, val stateHandler: Handler? = null, val historyScreen: KClass<*>? = null, val xpData: XPData = XPData()) {
        BATTLE_BOX_QUADS(
            listOf("battle_box", "!arena"),
            "battle_box",
            "island_interface/game/battle_box/icon",
            "Battle Box",
            StarLevelGame.BATTLE_BOX,
            BattleBox,
            BattleBoxHistory::class,
            XPData(
                basicStatisticTable = hashMapOf(
                    "battle_box_quads_rounds_played" to 30,
                    "battle_box_quads_team_rounds_won" to 45,
                    "battle_box_quads_players_eliminated" to 10,
                )
            )
        ),
        BATTLE_BOX_ARENA(
            listOf("battle_box", "arena"),
            "battle_box",
            "island_interface/game/battle_box_arena/icon",
            "Battle Box Arena",
            StarLevelGame.BATTLE_BOX,
            BattleBoxArena,
            BattleBoxArenaHistory::class,
            XPData(
                basicStatisticTable = hashMapOf(
                    "battle_box_arena_rounds_played" to 30,
                    "battle_box_arena_team_rounds_won" to 45,
                    "battle_box_arena_players_eliminated" to 10,
                )
            )
        ),
        SKY_BATTLE_QUADS(listOf("sky_battle", "quad"),
            "sky_battle",
            "island_interface/game/sky_battle/icon",
            "Sky Battle",
            StarLevelGame.SKY_BATTLE,
            SkyBattleQuads,
            SkyBattleQuadsHistory::class,
            xpData = XPData(
                customStatisticTables = hashMapOf(
                    "survival" to hashMapOf(
                        0 to 0,
                        30 to 25,
                        60 to 50,
                        90 to 75,
                        120 to 100,
                        150 to 150,
                        180 to 200,
                        210 to 250
                    ),
                    "placement" to hashMapOf(
                        13 to 0,
                        12 to 75,
                        10 to 100,
                        7 to 125,
                        4 to 175,
                        3 to 200,
                        2 to 250,
                        1 to 300
                    ),
                )
            )
        ),
        SKY_BATTLE_SOLOS(
            listOf("sky_battle", "solo"),
            "sky_battle",
            "island_interface/game/sky_battle_solo/icon",
            "Sky Battle Solo",
            StarLevelGame.SKY_BATTLE,
            SkyBattleSolo,
            SkyBattleSoloHistory::class,
            XPData(
                basicStatisticTable = hashMapOf(
                    "sky_battle_solos_players_eliminated" to 15
                ),
                customStatisticTables = hashMapOf(
                    "survival" to hashMapOf(
                        0 to 0,
                        30 to 25,
                        60 to 50,
                        90 to 75,
                        120 to 100,
                        150 to 150,
                        180 to 200,
                        210 to 250
                    ),
                    "placement" to hashMapOf(
                        5 to 0,
                        4 to 100,
                        3 to 150,
                        2 to 200,
                        1 to 250
                    )
                )
            )
        ),
        DYNABALL(
            listOf("dynaball"),
            "dynaball",
            "island_interface/game/dynaball/icon",
            "Dynaball",
            StarLevelGame.DYNABALL,
            xpData = XPData(
                basicStatisticTable = hashMapOf(
                    "dynaball_wins" to 150
                ),
                customStatisticTables = hashMapOf(
                    "players_stuck" to hashMapOf(
                        1 to 5,
                        2 to 10,
                        4 to 20,
                        6 to 30,
                        8 to 50,
                        10 to 75,
                        15 to 100
                    ),
                    "survival" to hashMapOf(
                        30 to 20,
                        60 to 40,
                        90 to 60,
                        120 to 80,
                        150 to 100,
                        180 to 120,
                        210 to 140,
                        240 to 160,
                        270 to 180,
                        300 to 200,
                        330 to 220,
                        360 to 240,
                        390 to 260,
                        420 to 280,
                        450 to 300
                    )
                )
            )
        ),
        TGTTOS(listOf("tgttos"),
            "tgttos",
            "island_interface/game/tgttosawaf/icon", // awaf? but there is no fans.. only chicken..
            "To Get To The Other Side",
            StarLevelGame.TGTTOS,
            xpData = XPData(
                customStatisticTables = hashMapOf(
                    "round_placement" to hashMapOf(
                        16 to 50,
                        8 to 60,
                        7 to 70,
                        6 to 80,
                        5 to 100,
                        4 to 110,
                        3 to 120,
                        2 to 130,
                        1 to 150
                    )
                )
            )
        ),
        HOLE_IN_THE_WALL(
            listOf("hole_in_the_wall"),
            "hole_in_the_wall",
            "island_interface/game/hole_in_the_wall/icon",
            "Hole in the Wall",
            StarLevelGame.HOLE_IN_THE_WALL,
            HoleInTheWall,
            HoleInTheWallHistory::class,
            xpData = XPData(
                customStatisticTables = hashMapOf(
                    "placement" to hashMapOf(
                        9 to 0,
                        8 to 50,
                        7 to 60,
                        6 to 70,
                        5 to 80,
                        4 to 90,
                        3 to 120,
                        2 to 150,
                        1 to 180
                    ),
                    "walls_survived" to hashMapOf(
                        0 to 0,
                        2 to 15,
                        4 to 25,
                        5 to 35,
                        8 to 40,
                        10 to 45,
                        12 to 50,
                        14 to 60,
                        16 to 70,
                        18 to 80,
                        20 to 90,
                        22 to 100,
                        24 to 110,
                        26 to 120,
                        28 to 130,
                        30 to 150
                    )
                )
            )
        ),
        PW_SURVIVAL(listOf("parkour_warrior", "survival"),
            "parkour_warrior",
            "island_interface/game/parkour_warrior/icon",
            "Parkour Warrior Survivor",
            StarLevelGame.PARKOUR_WARRIOR,
            ParkourWarriorSurvivor,
            ParkourWarriorSurvivorHistory::class,
            xpData = XPData(
                basicStatisticTable = hashMapOf(
                    "pw_survival_final_duel_wins" to 350
                ),
                customStatisticTables = hashMapOf(
                    "leap_reached" to hashMapOf(
                        0 to 25,
                        1 to 50,
                        2 to 75,
                        3 to 100,
                        4 to 125,
                        5 to 175,
                        6 to 275,
                        7 to 275,
                        8 to 350
                    ),
                    "leap_champions" to hashMapOf(
                        0 to 0,
                        1 to 30,
                        2 to 50,
                        3 to 60,
                        4 to 70,
                        5 to 80,
                        6 to 90,
                        7 to 100
                    )
                )
            )
        ),
        PW_SOLO(listOf("parkour_warrior", "dojo"),
            "parkour_warrior",
            "island_interface/game/parkour_warrior/solo/icon",
            "Parkour Warrior Dojo",
            StarLevelGame.PARKOUR_WARRIOR
        ),
        ROCKET_SPLEEF(
            listOf("rocket_spleef"),
            "rocket_spleef",
            "island_interface/game/rocket_spleef/icon",
            "Rocket Spleef Rush",
            StarLevelGame.ROCKET_SPLEEF,
            xpData = XPData(
                customStatisticTables = hashMapOf(
                    "survival" to hashMapOf(
                        30 to 25,
                        60 to 50,
                        90 to 75,
                        120 to 100,
                        180 to 150,
                        240 to 250
                    ),
                    "direct_hits" to hashMapOf(
                        1 to 5,
                        2 to 10,
                        3 to 15,
                        4 to 20,
                        6 to 25,
                        8 to 30,
                        10 to 50,
                        15 to 75,
                        20 to 100
                    )
                )
            )
        ),
        FISHING(listOf("fishing"),
            "fishing",
            "island_interface/fishing/perk_icon/speedy_rod",
            "Fishing",
            null
        ),
        PLOBBY(
            listOf("session"),
            "session",
            "island_interface/social/session/icon",
            "Private Lobby",
            null,
            Plobby
        );

        val xpStatistic = "${name.lowercase()}_xp_earned"
        val gamesPlayedStatistic = "${name.lowercase()}_games_played"
    }

    @Serializable
    data class XPGain(
        val amount: Int,
        val timestamp: Long,
        val source: XPSource
    )

    data class Claimable(
        var completed: Int,
        val total: Int,
        var currentXP: Int,
        var requiredXP: Int
    )

    var projectedXP = 0

    var dialog: XPInfoDialog? = null
    var dialogLocation: Vector2 = Vector2(10, 10)
    var dialogShowBreakdown = false
    var currentGames: MutableList<XPSource> = mutableListOf()
    var currentStarLevelGame: StarLevelGame? = null
    var inLobby: Boolean = true
    var dailyMeter: Claimable = Claimable(0, 7, 0, 500)
    var weeklyVault: Claimable = Claimable(0, 20, 0, 500)

    val todayXP = XPSource.entries.associateWithTo(EnumMap(XPSource::class.java)) { 0 }
    val todayXPEntries = XPSource.entries.associateWithTo(EnumMap(XPSource::class.java)) { 0 }
    var totalXPToday = 0

    var openedGame: XPSource? = null

    // Event related
    var seaMonstersActive = false
    var seaMonstersEnergyMeter: Claimable = Claimable(0, 40, 0, 500)

    override fun init() {
        MCCStatisticEvent.EVENT.register { packet -> mccStatistic(packet) }
        MCCServerEvent.EVENT.register { packet -> mccServer(packet) }
        ContainerOpenEvent.EVENT.register { packet -> containerOpen(packet) }
        ItemTooltipCallback.EVENT.register { item, _, _, components -> tooltipAdd(item, components) }
        ContainerSetSlotEvent.EVENT.register { packet -> containerSetSlot(packet) }
        SlotClickEvent.EVENT.register { slot, screen, input, info, i -> slotClick(slot, screen, input, info, i) }
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, id), hotbarXPInfoLayer())
        ClientTickEvents.END_CLIENT_TICK.register {
            if (openedGame == null) return@register
            if (openedGame!!.historyScreen == null) return@register

            openScreenDelay--

            if (openScreenDelay == 0) {
                openScreenDelay = 6
                Minecraft.getInstance().gui.setScreen((openedGame!!.historyScreen as KClass<*>).createInstance() as Screen?) // idk brahhh
                openedGame = null
            }
        }
    }

    var openScreenDelay = 6

    fun mccStatistic(packet: ClientboundMccStatisticPacket) {
        handleXPStatistic(packet)
        handleProjectedXPStatistics(packet)
    }

    fun refreshDialog() {
        todayXP.replaceAll { _, _ -> 0 }
        todayXPEntries.replaceAll { _, _ -> 0 }

        val today = if (Config.values.startDayAtQuestRefresh)
            Instant.fromEpochSeconds(Clock.System.now().epochSeconds - (60 * 60 * 10)).toLocalDateTime(TimeZone.UTC)
        else Instant.fromEpochSeconds(Clock.System.now().epochSeconds).toLocalDateTime(TimeZone.currentSystemDefault())

        Galapagos.save.xpGains.forEach {
            val date = if (Config.values.startDayAtQuestRefresh)
                Instant.fromEpochSeconds(it.timestamp - (60 * 60 * 10)).toLocalDateTime(TimeZone.UTC)
            else Instant.fromEpochSeconds(it.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())

            if (date.day != today.day || date.month != today.month || date.year != today.year) return@forEach

            todayXP[it.source] = todayXP[it.source]!! + it.amount
            todayXPEntries[it.source] = todayXPEntries[it.source]!! + 1
        }

        totalXPToday = todayXP.entries.sumOf { it.value }

        if (!Config.values.xpInfoWindow.shouldDisplay() || !enabled) {
            dialog?.close()
            return
        }

        dialogLocation = Vector2(dialog?.x ?: 10, dialog?.y ?: 10)

        if (dialog != null) {
            dialog!!.close()
        }

        dialog = XPInfoDialog(dialogLocation.x, dialogLocation.y)
        DialogContainer += dialog!!
    }

    fun getXPBoost(): Double {
        val actionBar = (Minecraft.getInstance().gui.hud as HudAccessor).`galapagos$getOverlayMesssageString`() ?: Component.empty()

        return when {
            actionBar.string.contains(Glyphs.getGlyph("_fonts/icon/xp_bonus_20.png")) -> 1.2
            actionBar.string.contains(Glyphs.getGlyph("_fonts/icon/xp_bonus.png")) -> 1.3
            actionBar.string.contains(Glyphs.getGlyph("_fonts/icon/xp_bonus_50.png")) -> 1.5
            else -> 1.0
        }
    }

    fun handleXPStatistic(packet: ClientboundMccStatisticPacket) {

        val source = if (currentGames.contains(XPSource.PLOBBY)) {
            if (packet.statistic == "total_xp_earned") XPSource.PLOBBY else null
        } else XPSource.entries.find { packet.statistic == it.xpStatistic }
        if (source == null) return

        // fishing xp stat returns the boosted amount, games don't, soo...
        val amount = if (source == XPSource.FISHING || source == XPSource.PLOBBY) packet.value else (packet.value.toDouble() * getXPBoost()).roundToInt()

        val gain = XPGain(amount = amount, source = source, timestamp = Clock.System.now().epochSeconds)
        Galapagos.save.xpGains.add(gain)

        dailyMeter.currentXP = (dailyMeter.currentXP + amount).coerceIn(0..dailyMeter.requiredXP)
        weeklyVault.currentXP = (weeklyVault.currentXP + amount)
        if (weeklyVault.currentXP >= weeklyVault.requiredXP && weeklyVault.completed < weeklyVault.total) {
            weeklyVault.completed++
            if (weeklyVault.completed != weeklyVault.total) {
                weeklyVault.currentXP -= weeklyVault.requiredXP
                weeklyVault.requiredXP = WeeklyVaultInfo.claimXP(weeklyVault.completed)
            } else {
                weeklyVault.currentXP = weeklyVault.requiredXP
            }
        }

        seaMonstersEnergyMeter.currentXP = (seaMonstersEnergyMeter.currentXP + amount).coerceIn(0..seaMonstersEnergyMeter.requiredXP)

        if (source.starLevelGame != null) {
            Galapagos.save.starLevelXP[source.starLevelGame] = Galapagos.save.starLevelXP[source.starLevelGame]!! + packet.value
        }

        if (Galapagos.save.selectedFaction != null) {
            Galapagos.save.factionXP[Galapagos.save.selectedFaction!!] = Galapagos.save.factionXP[Galapagos.save.selectedFaction]!! + amount
        }

        refreshDialog()
    }

    fun handleProjectedXPStatistics(packet: ClientboundMccStatisticPacket) {
        if (currentGames.size != 1) return
        val currentGame = currentGames.first()
        val xpData = currentGame.xpData
        xpData.basicStatisticTable.forEach { (statistic, xp) ->
            if (packet.statistic == statistic) projectedXP += xp
        }
    }

    fun mccServer(packet: ClientboundMccServerPacket) {
        if (dialog == null || dialog?.state?.isClosing == true) {
            dialog = XPInfoDialog(dialogLocation.x, dialogLocation.y)
            DialogContainer += dialog!!
        }

        currentGames.clear()
        currentStarLevelGame = null

        inLobby = packet.server == "lobby" || packet.server == "fishing"

        if (packet.types.contains("session")) {
            currentGames.add(XPSource.PLOBBY)
        } else {
            if (packet.server == "lobby") {
                XPSource.entries.forEach { if (packet.types.contains(it.lobbyServerType)) currentGames.add(it) }
            } else {
                XPSource.entries.forEach {
                    if (it.serverTypes.all { type ->
                        if (type.startsWith("!")) !packet.types.contains(type.removePrefix("!")) else packet.types.contains(type)
                    }) currentGames.add(it)
                }

                projectedXP = 0
            }

            currentStarLevelGame = StarLevelGame.entries.find { packet.types.contains(it.name.lowercase()) }
        }

        if (
            ((packet.server == "lobby" || packet.server == "fishing") && Config.values.xpInfoWindow == Config.XPInfoDisplay.ENABLED_GAMES)
            || (packet.server == "game" && Config.values.xpInfoWindow == Config.XPInfoDisplay.ENABLED_LOBBY)
        ) {
            dialog?.close()
            return
        }
        refreshDialog()
    }

    val meterClaimsRegex = Regex("Daily Claims: (?<completed>\\d+)/(?<total>\\d+)")
    val vaultRewardsRegex = Regex("Stored Rewards: (?<claims>\\d+)/(?<max>\\d+)")
    val xpProgressRegex = Regex("Progress: (?<completed>[\\d,]+)/(?<total>[\\d,]+)")

    fun updateDailyMeter(item: ItemStack) {
        val meterClaimsMatch = item.findLore(meterClaimsRegex) ?: return
        val completedMeterClaims = meterClaimsMatch["completed"]?.value?.toIntOrNull() ?: return
        val totalMeterClaims = meterClaimsMatch["total"]?.value?.toIntOrNull() ?: return

        val meterProgressMatch = item.findLore(xpProgressRegex) ?: return
        val meterProgressCompleted = meterProgressMatch["completed"]?.value?.replace(",", "")?.toIntOrNull() ?: return
        val meterProgressTotal = meterProgressMatch["total"]?.value?.replace(",", "")?.toIntOrNull() ?: return

        dailyMeter = Claimable(
            completedMeterClaims,
            totalMeterClaims,
            meterProgressCompleted,
            meterProgressTotal
        )
    }

    fun updateWeeklyVault(item: ItemStack) {
        val vaultRewardsMatch = item.findLore(vaultRewardsRegex) ?: return
        val completedVaultRewards = vaultRewardsMatch["claims"]?.value?.toIntOrNull() ?: return
        val totalVaultRewards = vaultRewardsMatch["max"]?.value?.toIntOrNull() ?: return

        val vaultProgressMatch = item.findLore(xpProgressRegex) ?: return
        val vaultProgressCompleted = vaultProgressMatch["completed"]?.value?.replace(",", "")?.toIntOrNull() ?: return
        val vaultProgressTotal = vaultProgressMatch["total"]?.value?.replace(",", "")?.toIntOrNull() ?: return

        weeklyVault = Claimable(
            completedVaultRewards,
            totalVaultRewards,
            vaultProgressCompleted,
            vaultProgressTotal
        )
    }

    fun updateSeaMonstersEnergyMeter(item: ItemStack) {
        val meterClaimsMatch = item.findLore(meterClaimsRegex) ?: return
        val completedMeterClaims = meterClaimsMatch["completed"]?.value?.toIntOrNull() ?: return
        val totalMeterClaims = meterClaimsMatch["total"]?.value?.toIntOrNull() ?: return

        val meterProgressMatch = item.findLore(xpProgressRegex) ?: return
        val meterProgressCompleted = meterProgressMatch["completed"]?.value?.replace(",", "")?.toIntOrNull() ?: return
        val meterProgressTotal = meterProgressMatch["total"]?.value?.replace(",", "")?.toIntOrNull() ?: return

        seaMonstersEnergyMeter = Claimable(
            completedMeterClaims,
            totalMeterClaims,
            meterProgressCompleted,
            meterProgressTotal
        )
    }

    fun containerOpen(packet: ClientboundContainerSetContentPacket) {
        val screen = Minecraft.getInstance().gui.screen() ?: return

        if (screen.title.string.contains("ISLAND REWARDS")) {
            val dailyMeterItem = packet.items[13]
            val weeklyVaultItem = packet.items[16]

            updateDailyMeter(dailyMeterItem)
            updateWeeklyVault(weeklyVaultItem)

            val eventOrdersItem = packet.items.getOrNull(67) // 6767676767
            seaMonstersActive = eventOrdersItem?.itemName?.string == "Event Orders"
        }

        if (screen.title.string.contains("EVENT ORDERS")) {
            val energyMeterItem = packet.items[20]

            updateSeaMonstersEnergyMeter(energyMeterItem)
        }

        refreshDialog()
    }

    fun tooltipAdd(item: ItemStack, components: MutableList<Component>) {
        if (!enabled) return

        val screen = Minecraft.getInstance().gui.screen() ?: return
        if (!screen.title.string.contains("NAVIGATOR")) return

        val game = XPSource.entries.find { it.label == item.itemName.string } ?: return
        var index = components.indexOfFirst { it.string.contains("Click to") }
        if (index == -1) return

        if (Config.values.xpInfoNavigatorTodayXP) {
            components.add(index,
                Component.literal("Today's XP: ").withColor(TextColor.AQUA.value)
                    .append(Component.literal("%,d".format(todayXP[game])).withColor(0xFFFFFF))
            )
            index++
        }

        if (game != XPSource.PW_SOLO && game != XPSource.FISHING) { // doesn't make sense to have this line for these games
            if (todayXPEntries[game]!! != 0 && Config.values.xpInfoNavigatorTodayAverageXP) {
                components.add(index,
                    Component.literal("Average XP/Game: ").withColor(TextColor.AQUA.value)
                        .append(Component.literal("%,d".format(todayXP[game]!! / todayXPEntries[game]!!)).withColor(0xFFFFFF))
                        .append(Component.literal(" (Today)").withColor(TextColor.GRAY.value))
                )
                index++
            }

            if (Galapagos.save.gamesPlayed.getOrDefault(game, 0) != 0 && Config.values.xpInfoNavigatorAlltimeAverageXP) {
                components.add(index,
                    Component.literal("Average XP/Game: ").withColor(TextColor.AQUA.value)
                        .append(Component.literal("%,d".format(Galapagos.save.gameXP[game]!! / Galapagos.save.gamesPlayed[game]!!)).withColor(0xFFFFFF))
                        .append(Component.literal(" (All-Time, Unmultiplied)").withColor(TextColor.GRAY.value))
                )
                index++
            }
        }

        //whatever bro
        if (Config.values.xpInfoNavigatorAlltimeAverageXP || Config.values.xpInfoNavigatorTodayXP || Config.values.xpInfoNavigatorTodayAverageXP) {
            components.add(index, Component.empty())
        }

        if (game == XPSource.PW_SOLO || game == XPSource.FISHING) return
        if (!Config.values.xpInfoNavigatorViewHistoryEnabled) return

        var endIndex = components.indexOfFirst { it.string.contains("minecraft:") } // if you have f3+h on :P
        if (endIndex == -1) { endIndex = components.size - 1 } // if you dont !

        if (game.historyScreen != null) {
            components.add(
                endIndex, Component.empty()
                    .append(Glyphs.getGlyphComponent("_fonts/icon/click_action_shift.png"))
                    .append(Component.literal("+").withColor(0xecd584))
                    .append(Glyphs.getGlyphComponent("_fonts/icon/click_action_left.png"))
                    .append(Component.literal(" > ").withColor(TextColor.DARK_GRAY.value))
                    .append(Component.literal("Shift-Click to ").withColor(0xecd584))
                    .append(Component.literal("View Past Games").withColor(0xfee761))
            )
        } else if (game.stateHandler != null) {
            components.add(
                endIndex, Component.empty()
                    .append(Glyphs.getGlyphComponent("_fonts/icon/warning_blue.png"))
                    .append(Component.literal(" History for this game is coming Soon™!").withColor(TextColor.AQUA.value))
            )

            components.add(
                endIndex + 1, Component.literal("However, games are currently being tracked!").withStyle(Style.EMPTY.withItalic(true))
            )
        } else {
            components.add(
                endIndex, Component.empty()
                    .append(Glyphs.getGlyphComponent("_fonts/icon/warning_blue.png"))
                    .append(Component.literal(" History for this game is coming Soon™!").withColor(TextColor.AQUA.value))
            )
        }

    }

    fun containerSetSlot(packet: ClientboundContainerSetSlotPacket) {
        val screen = Minecraft.getInstance().gui.screen() ?: return

        if (packet.item.itemName.string == "Daily Meter" && screen.title.string.contains("ISLAND REWARDS")) updateDailyMeter(packet.item)
        if (packet.item.itemName.string == "Weekly Vault" && screen.title.string.contains("ISLAND REWARDS")) updateWeeklyVault(packet.item)
        // Event
        if (packet.item.itemName.string == "Event Energy Meter" && screen.title.string.contains("EVENT ORDERS")) updateSeaMonstersEnergyMeter(packet.item)

        refreshDialog()
    }

    fun slotClick(slot: Slot, screen: ContainerScreen, input: ContainerInput, info: CallbackInfo, button: Int) {
        if (!enabled) return
        if (!Config.values.xpInfoNavigatorViewHistoryEnabled) return
        if (input != ContainerInput.QUICK_MOVE) return
        if (button != 0) return
        if (!screen.title.string.contains("NAVIGATOR")) return

        val game = XPSource.entries.find { it.label == slot.item.itemName.string } ?: return
        if (game.historyScreen == null) return

        info.cancel()

        openedGame = game
        playMcciSound("ui.click_normal")
        playMcciSound("ui.game_kiosk_open")
        Minecraft.getInstance().connection!!.send(ServerboundContainerClosePacket(Minecraft.getInstance().player!!.containerMenu.containerId))
    }

    fun hotbarXPInfoLayer(): HudElement {
        return element@{ graphics, _ ->
            if (!enabled) return@element
            if (!onIsland()) return@element
            if (GameStateHandler.currentState == null) return@element
            if (GameStateHandler.currentState is GameStateHandler.GameState.Plobby) return@element
            val font = FontDescription.Resource(Identifier.fromNamespaceAndPath("mcc", "hud"))

            graphics.text(
                Minecraft.getInstance().font,
                Component.literal("Projected XP: ").withColor(TextColor.GRAY.value).withStyle(Style.EMPTY.withFont(font))
                    .append(Component.literal("%,d".format(((GameStateHandler.currentState?.projectedXP()?.toDouble() ?: 0.0) * getXPBoost()).roundToInt())).withColor(0xFFFFFF)),
                graphics.guiWidth() / 2 + 93, graphics.guiHeight() - 22,
                ARGB.opaque(0xFFFFFF)
            )
        }
    }
}