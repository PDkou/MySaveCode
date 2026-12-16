package com.howling.openedagain.core

import java.time.ZoneId
import kotlin.test.Test

// v0.150: was a plain `object` with a @JvmStatic main() calling each
// check in sequence -- no @Test annotations, so `gradle :core:test`
// compiled this file but never actually executed it (confirmed by
// reproducing the test task in isolation: it reported "0 tests, 0
// failures"). Converted to a real JUnit-discoverable class so CI's
// `gradle :core:test` genuinely runs these checks instead of only
// compiling them. `check()` calls are left as-is -- they already throw
// on failure, which JUnit reports as a failing test either way.
class DetectorRegressionTest {

    @Test
    fun sameAppActivityMerge() {
        val e = listOf(
            AppUsageEvent(null, EventType.UNLOCK, 1_000),
            AppUsageEvent("a", EventType.FOREGROUND, 2_000),
            AppUsageEvent("a", EventType.BACKGROUND, 4_000),
            AppUsageEvent("a", EventType.FOREGROUND, 4_500),
            AppUsageEvent("a", EventType.BACKGROUND, 8_000)
        )
        val sessions = SessionBuilder().build(e)
        check(sessions.size == 1)
        check(sessions[0].visits.size == 1) { "same app activity hops should merge" }
        check(sessions[0].visits[0].durationMs == 6_000L)
    }

    @Test
    fun unlockGapRarity() {
        val sessions = listOf(
            UsageSession(3_000, 8_000, listOf(AppVisit("social", 3_000, 8_000)), unlockTime = 1_000)
        )
        val incidents = IncidentDetector(zoneId = ZoneId.of("UTC")).detectDay(sessions)
        val first = incidents.firstOrNull { it.type == IncidentType.FIRST_CONTACT }
        check(first != null && first.rarity == Rarity.EPIC) { "2s post-unlock should be EPIC" }
        check(first.metrics["afterUnlockMs"] == 2_000L)
    }

    @Test
    fun patrol() {
        var t = 100_000L
        val visits = (1..8).map {
            val v = AppVisit("app$it", t, t + 10_000)
            t += 12_000
            v
        }
        val s = UsageSession(visits.first().startTime, visits.last().endTime, visits)
        val incidents = IncidentDetector(zoneId = ZoneId.of("UTC")).detectDay(listOf(s))
        check(incidents.any { it.type == IncidentType.PATROL && it.rarity >= Rarity.EPIC })
    }

    // v0.150: this scenario used to alternate a/b across 7 visits (6
    // switches), which satisfied HIDDEN_LOOP's threshold back when
    // hiddenLoopSwitches was lower. The production default is now 12
    // (raised after director feedback that ordinary multitasking tripped
    // it too easily), but this test's data was never updated to match --
    // confirmed by actually running it: it currently fails. Extended to
    // 14 alternating visits (13 switches) so it clears the real
    // threshold with a one-switch margin rather than landing exactly on
    // the boundary. Visit spacing (5s apart, 4s long) is unchanged, so
    // the whole scenario still comfortably fits inside
    // hiddenLoopWindowMs (5 minutes): 13 * 5_000 + 4_000 = 69s.
    @Test
    fun hiddenLoop() {
        var t = 1_000_000L
        val pkgs = listOf("a","b","a","b","a","b","a","b","a","b","a","b","a","b")
        val visits = pkgs.map { pkg ->
            val v = AppVisit(pkg, t, t + 4_000)
            t += 5_000
            v
        }
        val s = UsageSession(visits.first().startTime, visits.last().endTime, visits)
        val incidents = IncidentDetector(zoneId = ZoneId.of("UTC")).detectDay(listOf(s))
        check(incidents.any { it.type == IncidentType.HIDDEN_LOOP && it.rarity == Rarity.HIDDEN })
    }

    @Test
    fun dailySummary() {
        val visits = listOf(
            AppVisit("a", 0, 10_000),
            AppVisit("b", 11_000, 31_000),
            AppVisit("a", 32_000, 37_000)
        )
        val summary = DailySummaryEngine(ZoneId.of("UTC")).build(listOf(UsageSession(0, 37_000, visits, 0)))
        check(summary.totalUsageMs == 35_000L)
        check(summary.openCount == 3)
        check(summary.switchCount == 2)
        check(summary.uniqueApps == 2)
        check(summary.topPackages.first().first == "b")
        check(summary.topPackages.first().second == 20_000L)
    }
}
