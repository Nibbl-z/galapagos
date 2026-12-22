package xyz.nibblz.galapagos.data

import kotlinx.serialization.Serializable
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos

@Serializable
enum class CosmeticTag(val maxDonations: Int, val core: CosmeticCore, val bonusCore: CosmeticCore) {
    STANDARD(10, CosmeticCore.STANDARD, CosmeticCore.MYTHIC) {
        override fun getCoresPerScavenge(rarity: Rarity): Int = when(rarity) {
            Rarity.COMMON -> 1
            Rarity.UNCOMMON -> 3
            Rarity.RARE -> 7
            Rarity.EPIC -> 15
            Rarity.LEGENDARY -> 35
            Rarity.MYTHIC -> 100
        }

        override fun getBonusCoresPerScavenge(rarity: Rarity, donations: Int): Double = when(rarity) {
            Rarity.COMMON -> 0.03
            Rarity.UNCOMMON -> 0.1
            Rarity.RARE -> 0.25
            Rarity.EPIC -> 0.5
            Rarity.LEGENDARY -> 1.0
            Rarity.MYTHIC -> 2.0
        } * if (donations == 10) 2.0 else 1.0

        override fun getRepPerDonation(rarity: Rarity): Int = rarity.trophies / 10
    },
    EXCLUSIVE(5, CosmeticCore.EXCLUSIVE, CosmeticCore.ARCANE) {
        override fun getCoresPerScavenge(rarity: Rarity): Int = when(rarity) {
            Rarity.RARE -> 2
            Rarity.EPIC -> 5
            Rarity.LEGENDARY -> 10
            Rarity.MYTHIC -> 30
            else -> 0
        }

        override fun getBonusCoresPerScavenge(rarity: Rarity, donations: Int): Double = when(rarity) {
            Rarity.RARE -> 0.06
            Rarity.EPIC -> 0.15
            Rarity.LEGENDARY -> 0.30
            Rarity.MYTHIC -> 1.0
            else -> 0.0
        } * if (donations == 5) 2.0 else 1.0

        override fun getRepPerDonation(rarity: Rarity): Int = rarity.trophies / 5
    },
    ARCANE(5, CosmeticCore.EXCLUSIVE, CosmeticCore.ARCANE) {
        override fun getCoresPerScavenge(rarity: Rarity): Int = 50
        override fun getBonusCoresPerScavenge(rarity: Rarity, donations: Int): Double = 1.0 * if (donations == 5) 2.0 else 1.0
        override fun getRepPerDonation(rarity: Rarity): Int = 30
    };

    abstract fun getRepPerDonation(rarity: Rarity): Int
    abstract fun getCoresPerScavenge(rarity: Rarity): Int
    abstract fun getBonusCoresPerScavenge(rarity: Rarity, donations: Int): Double
}

@Serializable
enum class CosmeticCollection(val label: String, val sprite: String, val bonus: Int) {
    ELEMENTAL("Elemental", "island_interface/crate_machine/pool/nature", 200),
    STANDARD_GAME("Standard Game", "island_items/game_pass/tgttos/1", 100),
    EXCLUSIVE_GAME("Exclusive Game", "island_items/game_pass/hitw/2", 200),
    EXCLUSIVE_SEASON("Exclusive Season", "island_items/infinibag/seasonal/token_s1", 300),
    EXCLUSIVE_VARIETY("Exclusive Variety", "island_items/infinibag/seasonal/token_variety", 100),
    GATE("Gate", "island_interface/navigator/arcane_gate", 100),
    FISHING("Fishing", "island_interface/fishing/perk_icon/speedy_rod", 100),
    PARTICLE("Particle", "island_interface/wardrobe/aura/icon", 50),
    BASIC_VENDOR("Basic Vendor", "island_interface/navigtor/pose", 50),
    ADVANCED_VENDOR("Advanced Vendor", "island_interface/wardrobe/pose_one", 100),
    TRIUMPH_VENDOR("Triumph Vendor", "island_interface/wardrobe/pose_two", 200),
    SPECIAL("Special", "island_interface/wardrobe/flag_golden", 0)
}

data class CoreConversion(
    val toStandard: Double?,
    val toExclusive: Double?,
    val toMythic: Double?,
    val toArcane: Double?
) {
    operator fun get(core: CosmeticCore) =
        when(core) {
            CosmeticCore.STANDARD -> toStandard
            CosmeticCore.EXCLUSIVE -> toExclusive
            CosmeticCore.MYTHIC -> toMythic
            CosmeticCore.ARCANE -> toArcane
        }
}

enum class CosmeticCore(
    val label: String,
    val color: Int,
    val glyph: String,
    val conversion: CoreConversion
) {
    STANDARD("Standard Core", Rarity.UNCOMMON.color, "\uE005", CoreConversion(null, 0.1, 0.0, 0.0)),
    EXCLUSIVE("Exclusive Core", 0xfbff82, "\uE006", CoreConversion(10.0, null, 0.0, 0.0)),
    MYTHIC("Mythic Core", Rarity.MYTHIC.color, "\uE003", CoreConversion(25.0, 2.5, null, 0.05)),
    ARCANE("Arcane Core", TextColor.LIGHT_PURPLE.value, "\uE004", CoreConversion(250.0, 25.0, 10.0, null));

    fun getComponent(): MutableComponent {
        return Component.literal(this.glyph).withColor(0xffffff).withStyle(Style.EMPTY.withFont(Galapagos.font))
    }
}

@Serializable
data class Cosmetic(
    val name: String,
    val collection: CosmeticCollection,
    val tag: CosmeticTag,
    var isOwned: Boolean,
    var donations: Int,
    val rarity: Rarity,
    val isColorable: Boolean,
    var isColored: Boolean
) {
    val repPerDonation
        get() = this.tag.getRepPerDonation(this.rarity)

    val rep
        get() = donations * repPerDonation

    val coresPerScavenge
        get() = this.tag.getCoresPerScavenge(this.rarity)

    val bonusCoresPerScavenge
        get() = this.tag.getBonusCoresPerScavenge(this.rarity, this.donations)
}
