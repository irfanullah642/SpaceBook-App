package pk.wantuch.spacebook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.wantuch.spacebook.domain.access.AccessRules
import pk.wantuch.spacebook.domain.model.Access
import pk.wantuch.spacebook.domain.model.Entitlements
import pk.wantuch.spacebook.domain.model.PlanEntitlement
import pk.wantuch.spacebook.domain.model.Subscription
import java.time.Instant

/** The access rules on the domain's own models: no JSON, no Android. (AccessRulesTest runs the same rules on the server's real answers.) */
class AccessRulesDomainTest {
    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    private fun plan(read: String = "none", classes: List<String> = emptyList(), status: String = "active", expires: String = "2026-12-31T00:00:00Z", prep: Boolean = false) =
        Subscription(planType = "student", status = status, expiresAt = expires, ent = PlanEntitlement(read = read, classes = classes, prep = prep))

    @Test fun aSignedInPhoneWithNoFreshAnswerStillGetsAFreeAccountsTwoChapters() {
        assertEquals(1, AccessRules.effectiveFreeChapters(signedIn = false, serverFree = 1))
        assertEquals("signed in, the server still says demo: a free account's 2", 2, AccessRules.effectiveFreeChapters(signedIn = true, serverFree = 1))
        assertEquals("the server may give more", 5, AccessRules.effectiveFreeChapters(signedIn = true, serverFree = 5))
        assertEquals("the demo number is the server's own", 1, AccessRules.effectiveFreeChapters(signedIn = false, serverFree = 1))
    }

    @Test fun theFreeTierOpensOnlyTheFreeChapters() {
        val a = AccessRules.fromSubscriptions(Entitlements(), at("2026-12-01T00:00:00Z"))
        assertTrue(AccessRules.canRead(a, "cls9", "cls9-eng", 0))
        assertTrue(AccessRules.canRead(a, "cls9", "cls9-eng", 1))
        assertFalse(AccessRules.canRead(a, "cls9", "cls9-eng", 2))
        assertFalse(AccessRules.canRead(a, "cls9", "cls9-eng", 2, freeChapters = AccessRules.DEMO_CHAPTERS))
    }

    @Test fun aLevelPackOpensItsClassesAndAnEndedOneOpensNothing() {
        val e = Entitlements(signedIn = true, subscriptions = listOf(plan(read = "level", classes = listOf("cls9", "cls10"))))
        val during = AccessRules.fromSubscriptions(e, at("2026-12-01T00:00:00Z"))
        assertTrue(AccessRules.canRead(during, "cls9", "cls9-eng", 6))
        assertTrue(AccessRules.canRead(during, "cls10", "cls10-phy", 6))
        assertFalse("another class stays locked", AccessRules.canRead(during, "cls11", "cls11-phy", 6))
        val after = AccessRules.fromSubscriptions(e, at("2027-01-01T00:00:00Z"))
        assertFalse("the plan has ended", AccessRules.canRead(after, "cls9", "cls9-eng", 6))
    }

    @Test fun aSuspendedPlanOpensNothingEvenBeforeItsEndDate() {
        val e = Entitlements(signedIn = true, subscriptions = listOf(plan(read = "all", status = "suspended")))
        val a = AccessRules.fromSubscriptions(e, at("2026-12-01T00:00:00Z"))
        assertFalse(a.readAll)
        assertFalse(AccessRules.canRead(a, "cls9", "cls9-eng", 6))
    }

    @Test fun theTestPrepPlanLiftsOnlyThePrepLimitAndTheOwnerLiftsEverything() {
        val withPrep = AccessRules.fromSubscriptions(Entitlements(signedIn = true, subscriptions = listOf(plan(prep = true))), at("2026-12-01T00:00:00Z"))
        assertTrue(AccessRules.unlimited(withPrep, "prep_q"))
        assertFalse("a prep plan does not open the paper", AccessRules.unlimited(withPrep, "paper", subject = "cls9-eng"))
        assertFalse(AccessRules.unlimited(Access(), "prep_q"))
        assertTrue(AccessRules.unlimited(Access(), "prep_q", owner = true))
        assertTrue(AccessRules.canRead(Access(), "cls9", "cls9-eng", 9, owner = true))
    }

    @Test fun aPhoneThatIsNotOneOfTheAccountsDevicesGetsNoPaidAccess() {
        val blocked = Access(deviceBlocked = true, readClasses = listOf("cls9"))
        val e = Entitlements(signedIn = true, access = blocked, subscriptions = listOf(plan(read = "all")))
        assertEquals(blocked, AccessRules.fromSubscriptions(e, at("2026-12-01T00:00:00Z")))
    }

    @Test fun aFeatureIsAllowedUnlessTheServerSaysFalse() {
        val e = Entitlements(features = mapOf("books" to true, "games" to false))
        assertTrue(e.allows("books")); assertTrue(e.allows("anything-unknown")); assertFalse(e.allows("games"))
        assertTrue("an unlocked person has every feature", Entitlements(unlocked = true, features = mapOf("games" to false)).allows("games"))
    }
}
