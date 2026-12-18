package com.Lino.battlePass.utils;

import com.Lino.battlePass.models.PlayerData;

/** Applies XP using a wide accumulator while preserving feedback for each gained level. */
public final class ExperienceProgression {
    public static final int MAX_FEEDBACK_LEVELS = 100;
    private ExperienceProgression() {
    }

    /** Computes the XP required to advance from {@code level} to {@code level + 1}. */
    public static int xpForLevel(int level, int baseXp, double multiplier, int maxXpPerLevel) {
        int base = Math.max(1, baseXp);
        int cap = maxXpPerLevel > 0 ? Math.max(base, maxXpPerLevel) : Integer.MAX_VALUE;
        if (level <= 1 || !Double.isFinite(multiplier) || multiplier <= 1.0 || cap == base) {
            return base;
        }
        double scaled = base * Math.pow(multiplier, level - 1);
        if (!Double.isFinite(scaled) || scaled >= cap) {
            return cap;
        }
        return (int) Math.max(base, Math.min(cap, Math.round(scaled)));
    }

    public static int add(PlayerData data, int amount, int xpPerLevel, int maxLevel, Runnable onLevelUp) {
        return add(data, amount, xpPerLevel, 1.0, 0, maxLevel, onLevelUp);
    }

    public static int add(PlayerData data, int amount, int baseXp, double multiplier, int maxXpPerLevel,
                          int maxLevel, Runnable onLevelUp) {
        long remaining = (long) Math.max(0, data.xp) + Math.max(0, amount);
        int base = Math.max(1, baseXp);
        int cap = maxXpPerLevel > 0 ? Math.max(base, maxXpPerLevel) : Integer.MAX_VALUE;
        int levels = 0;
        while (data.level < maxLevel) {
            int cost = xpForLevel(data.level, base, multiplier, cap);
            if (remaining < cost) {
                break;
            }
            remaining -= cost;
            data.xp = (int) Math.min(Integer.MAX_VALUE, remaining);
            data.level++;
            data.totalLevels = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, data.totalLevels) + 1);
            levels++;
            onLevelUp.run();
        }
        data.xp = (int) Math.min(Integer.MAX_VALUE, remaining);
        return levels;
    }

    /** Presentation-only callback: preserve ordinary per-level feedback, summarize extreme grants at the final state. */
    public static long addWithLimitedFeedback(PlayerData data, int amount, int xpPerLevel, int maxLevel, Runnable feedback) {
        return addWithLimitedFeedback(data, amount, xpPerLevel, 1.0, 0, maxLevel, feedback);
    }

    /** Presentation-only callback: preserve ordinary per-level feedback, summarize extreme grants at the final state. */
    public static long addWithLimitedFeedback(PlayerData data, int amount, int baseXp, double multiplier,
                                              int maxXpPerLevel, int maxLevel, Runnable feedback) {
        long remaining = (long) Math.max(0, data.xp) + Math.max(0, amount);
        int base = Math.max(1, baseXp);
        int cap = maxXpPerLevel > 0 ? Math.max(base, maxXpPerLevel) : Integer.MAX_VALUE;
        long levelRoom = Math.max(0L, (long) maxLevel - data.level);
        if (!Double.isFinite(multiplier) || multiplier <= 1.0 || cap == base) {
            long gained = Math.min(remaining / base, levelRoom);
            if (gained <= MAX_FEEDBACK_LEVELS) {
                return add(data, amount, base, 1.0, 0, maxLevel, feedback);
            }
            data.level = (int) ((long) data.level + gained);
            data.totalLevels = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, data.totalLevels) + gained);
            data.xp = (int) Math.min(Integer.MAX_VALUE, remaining - gained * base);
            feedback.run();
            return gained;
        }

        // Simulate up to MAX_FEEDBACK_LEVELS + 1 levels without mutating PlayerData.
        long simLevel = data.level;
        long simRemaining = remaining;
        long gained = 0;
        while (gained <= MAX_FEEDBACK_LEVELS && simLevel < maxLevel) {
            int cost = xpForLevel(clampLevelForCost(simLevel), base, multiplier, cap);
            if (simRemaining < cost) {
                break;
            }
            simRemaining -= cost;
            simLevel++;
            gained++;
        }
        if (gained <= MAX_FEEDBACK_LEVELS) {
            return add(data, amount, base, multiplier, cap, maxLevel, feedback);
        }

        // Jump across constant-cost plateaus until remaining XP or the level cap runs out.
        while (simLevel < maxLevel) {
            if (simLevel < 1) {
                long toOne = Math.min(simRemaining / base, Math.min(1L - simLevel, (long) maxLevel - simLevel));
                if (toOne <= 0) {
                    break;
                }
                simRemaining -= toOne * base;
                simLevel += toOne;
                gained += toOne;
                continue;
            }
            int currentLevel = (int) simLevel;
            int cost = xpForLevel(currentLevel, base, multiplier, cap);
            if (simRemaining < cost) {
                break;
            }
            long afford = Math.min(simRemaining / cost, (long) maxLevel - simLevel);
            if (cost == cap) {
                simRemaining -= afford * cap;
                simLevel += afford;
                gained += afford;
                break;
            }
            int maxIndex = (int) (simLevel + afford - 1);
            int runEnd = findLastLevelWithCost(currentLevel, maxIndex, cost, base, multiplier, cap);
            long count = (long) runEnd - currentLevel + 1;
            simRemaining -= count * cost;
            simLevel += count;
            gained += count;
        }

        data.level = (int) ((long) data.level + gained);
        data.totalLevels = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, data.totalLevels) + gained);
        data.xp = (int) Math.min(Integer.MAX_VALUE, simRemaining);
        feedback.run();
        return gained;
    }

    /** Subtracts XP by walking down level thresholds without altering lifetime levels. */
    public static void remove(PlayerData data, int amount, int baseXp, double multiplier, int maxXpPerLevel) {
        if (amount <= 0) {
            return;
        }
        int base = Math.max(1, baseXp);
        int cap = maxXpPerLevel > 0 ? Math.max(base, maxXpPerLevel) : Integer.MAX_VALUE;
        long remainingToRemove = amount;
        long currentXp = Math.max(0, data.xp);
        if (currentXp >= remainingToRemove) {
            data.xp = (int) Math.min(Integer.MAX_VALUE, currentXp - remainingToRemove);
            return;
        }
        remainingToRemove -= currentXp;
        currentXp = 0;

        int level = data.level;
        if (level < 1) {
            data.level = 1;
            data.xp = 0;
            return;
        }
        while (remainingToRemove > 0 && level > 1) {
            int prevLevel = level - 1;
            int prevCost = xpForLevel(prevLevel, base, multiplier, cap);
            if (remainingToRemove <= prevCost) {
                level = prevLevel;
                currentXp = prevCost - remainingToRemove;
                remainingToRemove = 0;
                break;
            }
            long maxDrop = Math.min(remainingToRemove / prevCost, prevLevel);
            int minIndex = (int) (prevLevel - maxDrop + 1);
            int runStart = findFirstLevelWithCost(minIndex, prevLevel, prevCost, base, multiplier, cap);
            long count = (long) prevLevel - runStart + 1;
            remainingToRemove -= count * prevCost;
            level = runStart;
        }
        data.level = level;
        data.xp = (int) Math.min(Integer.MAX_VALUE, currentXp);
    }

    private static int clampLevelForCost(long level) {
        if (level <= 1) return 1;
        return (int) Math.min(Integer.MAX_VALUE, level);
    }

    private static int findLastLevelWithCost(int start, int limit, int cost, int base, double multiplier, int cap) {
        if (start >= limit || xpForLevel(start + 1, base, multiplier, cap) > cost) {
            return start;
        }
        int lo = start + 1;
        int hi = Math.min(limit, start + 2);
        while (hi < limit && xpForLevel(hi, base, multiplier, cap) == cost) {
            lo = hi;
            long next = (long) start + ((long) (hi - start) << 1);
            hi = next >= limit ? limit : (int) next;
        }
        if (xpForLevel(hi, base, multiplier, cap) == cost) {
            return hi;
        }
        while (lo + 1 < hi) {
            int mid = lo + ((hi - lo) >>> 1);
            if (xpForLevel(mid, base, multiplier, cap) == cost) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private static int findFirstLevelWithCost(int minIndex, int end, int cost, int base, double multiplier, int cap) {
        if (minIndex >= end || xpForLevel(end - 1, base, multiplier, cap) < cost) {
            return end;
        }
        int lo = minIndex;
        int hi = end - 1;
        if (xpForLevel(lo, base, multiplier, cap) == cost) {
            return lo;
        }
        while (lo + 1 < hi) {
            int mid = lo + ((hi - lo) >>> 1);
            if (xpForLevel(mid, base, multiplier, cap) == cost) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return hi;
    }
}
