package dev.skay1994.callblocker.domain

import kotlinx.serialization.Serializable

@Serializable
enum class RuleKind { PATTERN, DDD, PREFIX, INTERNATIONAL, NOT_IN_CONTACTS }
