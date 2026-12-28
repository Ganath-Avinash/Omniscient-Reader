package com.omniscientreader

import com.omniscientreader.data.progress.Levels
import com.omniscientreader.data.progress.Reward
import com.omniscientreader.data.shop.Purchase
import com.omniscientreader.data.shop.Shop
import com.omniscientreader.data.shop.ShopItem
import com.omniscientreader.data.shop.ShopKind
import com.omniscientreader.data.shop.ShopRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XpAndShopTest {
    @Test fun startsAsBeginnerAndEndsAsOmniscientReader() {
        assertEquals("Beginner", Levels.forXp(0).title)
        assertEquals("Omniscient Reader", Levels.forXp(6000).title)
        assertEquals("Omniscient Reader", Levels.forXp(999_999).title)
    }

    @Test fun levelChangesExactlyAtTheThreshold() {
        assertEquals(1, Levels.forXp(99).number); assertEquals(2, Levels.forXp(100).number)
        assertEquals(9, Levels.forXp(5999).number); assertEquals(10, Levels.forXp(6000).number)
    }

    @Test fun thresholdsAreStrictlyIncreasingAndNumberedInOrder() {
        Levels.all.zipWithNext { a, b -> assertTrue(b.xpNeeded > a.xpNeeded); assertEquals(a.number + 1, b.number) }
        assertEquals(0, Levels.all.first().xpNeeded)
    }

    @Test fun progressShowsHowFarThroughTheLevel() {
        val p = Levels.progress(175)               // level 2 is 100..250
        assertEquals(2, p.level.number); assertEquals(3, p.next?.number)
        assertEquals(75, p.xpIntoLevel); assertEquals(150, p.xpForLevel); assertEquals(0.5f, p.fraction, 0.001f)
    }

    @Test fun topLevelHasNoNextAndAFullBar() {
        val p = Levels.progress(7000)
        assertNull(p.next); assertEquals(1f, p.fraction, 0f)
    }

    @Test fun negativeXpIsTreatedAsZero() = assertEquals(1, Levels.forXp(-5).number)

    @Test fun levelUpIsDetectedFromTheReward() {
        assertTrue(Reward(10, 5, false, false, levelBefore = 1, levelAfter = 2).leveledUp)
        assertTrue(!Reward(10, 5, false, false, levelBefore = 2, levelAfter = 2).leveledUp)
    }

    private val paper = Shop.papers.first()

    @Test fun buyingNeedsEnoughCoins() {
        assertEquals(Purchase.NOT_ENOUGH_COINS, ShopRules.check(paper, paper.price - 1, emptySet(), 0))
        assertEquals(Purchase.OK, ShopRules.check(paper, paper.price, emptySet(), 0))
    }

    @Test fun cosmeticsCanOnlyBeBoughtOnce() {
        assertEquals(Purchase.ALREADY_OWNED, ShopRules.check(paper, 9999, setOf(paper.id), 0))
    }

    @Test fun freezesAreRepeatableUntilThreeAreHeld() {
        val f = Shop.freeze
        assertEquals(Purchase.OK, ShopRules.check(f, 9999, setOf(f.id), 2))        // already bought one before: still fine
        assertEquals(Purchase.FREEZES_FULL, ShopRules.check(f, 9999, emptySet(), 3))
        assertEquals(Purchase.NOT_ENOUGH_COINS, ShopRules.check(f, 10, emptySet(), 0))
    }

    @Test fun levelLockedGuidesNeedTheLevelEvenWithEnoughCoins() {
        val han = Shop.guideItem("han", "Han", 600, minLevel = 8)
        assertEquals(Purchase.LEVEL_TOO_LOW, ShopRules.check(han, 99999, emptySet(), 0, level = 7))
        assertEquals(Purchase.OK, ShopRules.check(han, 600, emptySet(), 0, level = 8))
        assertEquals(Purchase.NOT_ENOUGH_COINS, ShopRules.check(han, 599, emptySet(), 0, level = 8))
    }

    @Test fun dokjaNeedsTheOmniscientReaderTitle() {
        val dokja = com.omniscientreader.data.Characters.first { it.id == "dokja" }
        assertEquals("Omniscient Reader", Levels.all.first { it.number == dokja.minLevel }.title)
        assertEquals("Sage", Levels.all.first { it.number == com.omniscientreader.data.Characters.first { c -> c.id == "han" }.minLevel }.title)
        assertTrue(dokja.price > com.omniscientreader.data.Characters.first { it.id == "han" }.price)
    }

    @Test fun fullFreezesIsReportedBeforeMissingCoins() {
        assertEquals(Purchase.FREEZES_FULL, ShopRules.check(Shop.freeze, 0, emptySet(), 3))
    }

    @Test fun guideItemsUseTheCharacterId() {
        val g: ShopItem = Shop.guideItem("anna", "Anna", 400, minLevel = 8)
        assertEquals("guide_anna", g.id); assertEquals(ShopKind.GUIDE, g.kind); assertEquals("anna", g.characterId)
    }
}
