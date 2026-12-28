package com.omniscientreader.data.shop

/** Look of the Look up popup's paper. [CLASSIC] is free; the rest are bought in the shop. */
enum class PaperStyle(val label: String) { CLASSIC("Classic"), KRAFT("Kraft"), GRAPH("Graph"), NOTE("Sticky note") }

enum class ShopKind { FREEZE, PAPER, GUIDE }

data class ShopItem(
    val id: String,
    val kind: ShopKind,
    val name: String,
    val description: String,
    val price: Int,
    val paper: PaperStyle? = null,
    val characterId: String? = null,
    val minLevel: Int = 1,
)

object Shop {
    const val MAX_FREEZES = 3
    const val FREEZE_ID = "freeze"

    val freeze = ShopItem(FREEZE_ID, ShopKind.FREEZE, "Streak freeze", "Protects your streak on a missed day. You can hold up to $MAX_FREEZES.", 150)
    val papers = listOf(
        ShopItem("paper_kraft", ShopKind.PAPER, "Kraft paper", "Brown paper-bag popup.", 150, paper = PaperStyle.KRAFT),
        ShopItem("paper_graph", ShopKind.PAPER, "Graph paper", "Squared notebook popup.", 200, paper = PaperStyle.GRAPH),
        ShopItem("paper_note", ShopKind.PAPER, "Sticky note", "Yellow sticky-note popup.", 150, paper = PaperStyle.NOTE),
    )

    fun guideItem(characterId: String, name: String, price: Int, minLevel: Int = 1) =
        ShopItem("guide_$characterId", ShopKind.GUIDE, name, "A new guide to read with.", price, characterId = characterId, minLevel = minLevel)
}

enum class Purchase { OK, NOT_ENOUGH_COINS, ALREADY_OWNED, FREEZES_FULL, LEVEL_TOO_LOW }

/** The buying rules, kept separate from the database so they can be tested. */
object ShopRules {
    fun check(item: ShopItem, coins: Int, owned: Set<String>, freezesHeld: Int, level: Int = Int.MAX_VALUE): Purchase = when {
        item.kind == ShopKind.FREEZE && freezesHeld >= Shop.MAX_FREEZES -> Purchase.FREEZES_FULL
        item.kind != ShopKind.FREEZE && item.id in owned -> Purchase.ALREADY_OWNED
        level < item.minLevel -> Purchase.LEVEL_TOO_LOW
        coins < item.price -> Purchase.NOT_ENOUGH_COINS
        else -> Purchase.OK
    }
}
