package xyz.nibblz.galapagos.data

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.util.ARGB
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.util.Glyphs

data class LootPreviewCosmetic(
    var chance: Double,
    var isOwned: Boolean,
    var trophies: Int,
    var rep: Int,
    var perDonation: Int,
    var mythicCores: Double,
    var arcaneCores: Double
)

data class BlueprintLootPreview(
    var newCosmeticChance: Double = 0.0,
    var currentTrophies: Int = 0,
    var totalTrophies: Int = 0,
    var newRepChance: Double = 0.0,
    var currentRep: Int = 0,
    var totalRep: Int = 0,
    var trophiesPerRoll: Double = 0.0,
    var mythicCoresPerRoll: Double = 0.0,
    var arcaneCoresPerRoll: Double = 0.0
) {
    val newCosmeticTooltip: Component
        get() = Component.literal("New Cosmetic: ").withColor(TextColor.GRAY.value)
            .append(Component.literal("${Galapagos.decimalFormat.format(this.newCosmeticChance)}%").withColor(TextColor.GREEN.value))
            .append(Component.literal(" [").withColor(TextColor.GRAY.value))
            .append(Component.literal("${this.currentTrophies}/${this.totalTrophies} ").withColor(TextColor.GREEN.value))
            .append(Glyphs.getGlyphComponent("_fonts/icon/trophy/purple.png"))
            .append(Component.literal("]").withColor(TextColor.GRAY.value))

    val newRepTooltip: Component
        get() = Component.literal("New Royal Rep: ").withColor(TextColor.GRAY.value)
            .append(Component.literal("${Galapagos.decimalFormat.format(this.newRepChance)}%").withColor(0x9143f0))
            .append(Component.literal(" [").withColor(TextColor.GRAY.value))
            .append(Component.literal("${this.currentRep}/${this.totalRep} ").withColor(0x9143f0))
            .append(Glyphs.getGlyphComponent("_fonts/icon/royal_reputation.png"))
            .append(Component.literal("]").withColor(TextColor.GRAY.value))

    val trophiesPerRollTooltip: Component
        get() = Component.literal("Average Trophies/Roll: ").withColor(TextColor.GRAY.value)
            .append(Component.literal(Galapagos.decimalFormat.format(this.trophiesPerRoll) + " ").withColor(TextColor.GREEN.value))
            .append(Glyphs.getGlyphComponent("_fonts/icon/trophy/purple.png"))

    val mythicCoresPerRollTooltip: Component
        get() = Component.literal("Average Mythic Cores/Roll: ").withColor(TextColor.GRAY.value)
            .append(Component.literal(Galapagos.decimalFormat.format(this.mythicCoresPerRoll) + " ").withColor(TextColor.RED.value))
            .append(Component.literal("\uE003").withColor(0xffffff).withStyle(Style.EMPTY.withFont(Galapagos.font)))

    val arcaneCoresPerRollTooltip: Component
        get() = Component.literal("Average Arcane Cores/Roll: ").withColor(TextColor.GRAY.value)
            .append(Component.literal(Galapagos.decimalFormat.format(this.arcaneCoresPerRoll) + " ").withColor(TextColor.LIGHT_PURPLE.value))
            .append(Component.literal("\uE004").withColor(0xffffff).withStyle(Style.EMPTY.withFont(Galapagos.font)))

    fun update(lootPreviewCosmetics: List<LootPreviewCosmetic>) {
        this.newCosmeticChance = 0.0
        this.currentTrophies = 0
        this.totalTrophies = 0
        this.newRepChance = 0.0
        this.currentRep = 0
        this.totalRep = 0
        this.trophiesPerRoll = 0.0
        this.mythicCoresPerRoll = 0.0
        this.arcaneCoresPerRoll = 0.0

        var totalChance = 0.0

        lootPreviewCosmetics.forEach { totalChance += it.chance }

        lootPreviewCosmetics.forEach {
            val fixedChance = it.chance / totalChance

            this.mythicCoresPerRoll += it.mythicCores * fixedChance
            this.arcaneCoresPerRoll += it.arcaneCores * fixedChance

            if (!it.isOwned) {
                this.newCosmeticChance += fixedChance
                this.trophiesPerRoll += it.trophies * fixedChance
            } else {
                this.currentTrophies += it.trophies
            }

            if (it.trophies != it.rep) {
                this.newRepChance += fixedChance
                if (it.isOwned) this.trophiesPerRoll += it.perDonation * fixedChance
            }

            this.totalTrophies += it.trophies
            this.currentRep += it.rep
            this.totalRep += it.trophies
        }

        this.newCosmeticChance *= 100.0
        this.newRepChance *= 100.0
    }

    fun render(graphics: GuiGraphicsExtractor, x: Int, y: Int, w: Int, showCosmeticChance: Boolean, showRepChance: Boolean) {
        if (showCosmeticChance) {
            graphics.text(Minecraft.getInstance().font, Component.literal("New Cosmetic: ${Galapagos.decimalFormat.format(this.newCosmeticChance)}%"), x + w + 2, y + 30, ARGB.opaque(0x66fc56), true)
            graphics.text(Minecraft.getInstance().font, Component.literal("${this.currentTrophies}/${this.totalTrophies} ").append(
                Glyphs.getGlyphComponent("_fonts/icon/trophy/purple.png")), x + w + 2, y + 45, ARGB.opaque(0x66fc56), true)
        }

        if (showRepChance) {
            graphics.text(Minecraft.getInstance().font, Component.literal("New Rep: ${Galapagos.decimalFormat.format(this.newRepChance)}%"), x + w + 2, y + 60, ARGB.opaque(0x9143f0), true)
            graphics.text(Minecraft.getInstance().font, Component.literal("${this.currentRep}/${this.totalRep} ").append(
                Glyphs.getGlyphComponent("_fonts/icon/royal_reputation.png")), x + w + 2, y + 75, ARGB.opaque(0x9143f0), true)
        }
    }
}