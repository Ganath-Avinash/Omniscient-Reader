"""Python twin of StreakEngine.kt, run against the same scenarios as StreakEngineTest.kt. Keep in step."""
from dataclasses import dataclass, replace
from datetime import date, timedelta
from typing import Optional

@dataclass(frozen=True)
class S:
    current: int = 0; best: int = 0; freezes: int = 0; last: Optional[date] = None

def on_goal_met(s, today):
    if s.last == today or (s.last and s.last > today): return s
    missed = 0 if s.last is None else (today - s.last).days - 1
    if s.last is None: cur, fr = 1, s.freezes
    elif missed == 0: cur, fr = s.current + 1, s.freezes
    elif missed <= s.freezes: cur, fr = s.current + 1, s.freezes - missed
    else: cur, fr = 1, s.freezes
    earned = cur > s.current and cur % 7 == 0
    return replace(s, current=cur, best=max(s.best, cur), freezes=min(3, fr + 1) if earned else fr, last=today)

def display(s, today):
    if s.last is None: return (0, s.freezes, False)
    m = max((today - s.last).days - 1, 0)
    if m == 0: return (s.current, s.freezes, s.last != today)
    if m <= s.freezes: return (s.current, s.freezes - m, True)
    return (0, s.freezes, False)

d = date(2026, 3, 1)
def run(s, *offs):
    for o in offs: s = on_goal_met(s, d + timedelta(days=o))
    return s
t = []
s = run(S(), 0); t.append((s.current, s.best, s.freezes) == (1, 1, 0))
t.append(run(S(), 0, 0).current == 1)
t.append(run(S(), 0, 1, 2, 3).current == 4)
s = run(S(), *range(7)); t.append((s.current, s.freezes) == (7, 1))
s = run(S(), *range(28)); t.append((s.current, s.freezes) == (28, 3))
s = run(S(7, 7, 1, d), 2); t.append((s.current, s.freezes) == (8, 0))
s = run(S(14, 14, 2, d), 3); t.append((s.current, s.freezes) == (15, 0))
s = run(S(9, 9, 1, d), 3); t.append((s.current, s.best, s.freezes) == (1, 9, 1))
t.append(run(S(5, 5, 0, d), 2).current == 1)
s = run(S(5, 12, 0, d), 4); t.append((s.current, s.best) == (1, 12))
b = S(3, 3, 0, d + timedelta(days=5)); t.append(on_goal_met(b, d) == b)
st = S(6, 6, 0, d)
t.append(display(st, d + timedelta(days=1)) == (6, 0, True)); t.append(display(st, d) == (6, 0, False))
t.append(display(st, d + timedelta(days=3))[0] == 0)
t.append(display(S(7, 7, 1, d), d + timedelta(days=2)) == (7, 0, True))
print(sum(t), "/", len(t), "passed"); raise SystemExit(0 if all(t) else 1)
