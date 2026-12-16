package no.storjord.scoring.rules

enum class BowType { RECURVE, COMPOUND }

data class Archer(val name: String, val bowType: BowType, val membershipNumber: String)
