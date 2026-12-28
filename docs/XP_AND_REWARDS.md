# XP, coins and the shop (built, Day 4 early)

Decisions from Luna: XP levels from Beginner to Omniscient Reader that unlock titles; a separate coin currency for the shop; 2 locked guides (1 male, 1 female, shown greyed out until bought); streak freezes buyable, never more than 3 held.
In the app, "Ink" below is called coins. Levels live in `data/progress/Levels.kt`, prices in `data/shop/Shop.kt`.

## Adding the two locked guides
Put the two images in `src/`, then add two entries to `Characters` with `price = 400` (and an `artRes`). They appear in the Shop (greyed) and, once bought, in Settings.

(Original proposal follows.)

Goal: finishing the daily goal feels rewarding, and there is something worth saving up for, without pressure or tricks.

## Earning
| Action | Reward |
|---|---|
| Save a new word | +10 XP, +5 Ink |
| Meet the daily goal | +30 XP, +20 Ink |
| Every 7th streak day | +100 XP, +50 Ink (plus the freeze you already earn) |
| A full Monday to Sunday of goals | +150 Ink weekly bonus |
Re-saving a word and "I know this" give nothing (so it cannot be farmed). Cap Ink at about 100 a day.

Two numbers, kept simple:
- **XP** only goes up. It sets your **level** (Level 1 Rookie Reader, then Page Turner, Word Hunter, Bookworm, Lexicon Master...). Shown as a bar on Home.
- **Ink** is the spendable currency. Spending Ink never lowers your level.

## What Ink buys (all cosmetic)
1. **Locked guides**: more characters you unlock (300 to 800 Ink), each with their own voice settings and lines. We already have the slot: you supply the art. Locked guides show as a dark silhouette with a lock.
2. **Paper styles for the Look up popup**: kraft paper, graph paper, torn manga page, sticky note (150 to 250).
3. **Accent colours and theme packs**: today's six are free; add premium ones (sakura, midnight neon) at 150.
4. **Card frames and stickers** for the Home dashboard (speed lines, star stickers, halftone colours).
5. **Voice packs**: alternative pitch and speed per guide, "calm", "excited", "whisper" (150).
6. **Celebration effects** when the goal is met: sparkle burst, ink splash, confetti (100).
7. **Titles and badges** next to your level ("Night Reader", "30-day Flame").
8. **Streak freeze refill**: one extra freeze for 150 Ink (max 3 held). Optional; the free freezes still work.

## Guardrails
- No real money, no random "loot boxes", no countdown timers pushing you to buy. Everything shows its price.
- Core features (lookup, saving, streak) are never locked.
- Missing a day never takes Ink or XP away.
- Reduced motion and high contrast apply to every effect.

## How it fits the build
- Data: a `wallet` row (xp, ink) and an `unlock` table (itemId, unlockedAt), plus a catalogue file listing items and prices. Earning hooks into `ProgressRepository.recordNewWord`, the same place the streak is updated.
- Schedule: XP, levels and the Home bar fit Day 4 with milestones. The Shop screen and the first few items fit Day 5, or v1.1 if Day 5 is full.
- Needs from you: art for any extra guides, and a decision on one currency or two.

## Questions for Luna
1. One currency (XP is also what you spend) or two (XP for level, Ink for the shop)? Recommended: two.
2. How many locked guides do you want at launch, and can you supply the art?
3. Should freezes be buyable, or earned only?
