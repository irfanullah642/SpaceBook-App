package pk.wantuch.spacebook.data.remote

import pk.wantuch.spacebook.domain.model.PlanEntDto
import pk.wantuch.spacebook.domain.model.Access
import pk.wantuch.spacebook.domain.model.Entitlements
import pk.wantuch.spacebook.domain.model.FreeAllowance
import pk.wantuch.spacebook.domain.model.FreeUse
import pk.wantuch.spacebook.domain.model.PlanEntitlement
import pk.wantuch.spacebook.domain.model.Subscription

// The server's JSON models (Models.kt) -> the domain's models. Same field names; the data layer keeps the extras (flags, app lock, device
// limit, the raw "classes") that only the repository itself reads.

fun AccessDto.toDomain() = Access(readClasses, planClasses, paperSubjects, prep, readAll, studyAll, paperAll, all, deviceBlocked)

fun PlanEntDto.toDomain() = PlanEntitlement(read, study, paper, prep, classes)

fun FreeUseDto.toDomain() = FreeUse(limit, used)

fun FreeDto.toDomain() = FreeAllowance(chapters, tier, prepQ.toDomain(), planQ.toDomain(), paper.toDomain())

fun SubscriptionDto.toDomain() = Subscription(id, planType, label, status, startsAt, expiresAt, daysLeft, ent?.toDomain())

fun EntitlementsDto.toDomain() = Entitlements(
    plan = plan, signedIn = signedIn, unlocked = unlocked, access = access.toDomain(), free = free.toDomain(),
    subscriptions = subscriptions.map { it.toDomain() }, pendingPayments = pendingPayments, features = features,
)
