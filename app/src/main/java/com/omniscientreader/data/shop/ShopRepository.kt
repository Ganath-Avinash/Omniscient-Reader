package com.omniscientreader.data.shop

import androidx.room.withTransaction
import com.omniscientreader.data.db.AppDb
import com.omniscientreader.data.db.StreakState
import com.omniscientreader.data.db.Unlock
import com.omniscientreader.data.db.Wallet
import com.omniscientreader.data.progress.Levels

class ShopRepository(private val db: AppDb) {
    /** Buys [item] if the rules allow it. Coins, the unlock (or the extra freeze) change together or not at all. */
    suspend fun buy(item: ShopItem): Purchase = db.withTransaction {
        val wallet = db.wallet().get() ?: Wallet()
        val streak = db.streak().get() ?: StreakState()
        val owned = db.unlocks().ids().toSet()
        val result = ShopRules.check(item, wallet.coins, owned, streak.freezesLeft, Levels.forXp(wallet.xp).number)
        if (result == Purchase.OK) {
            db.wallet().upsert(wallet.copy(coins = wallet.coins - item.price))
            if (item.kind == ShopKind.FREEZE) db.streak().upsert(streak.copy(freezesLeft = streak.freezesLeft + 1))
            else db.unlocks().insert(Unlock(item.id, System.currentTimeMillis()))
        }
        result
    }
}
