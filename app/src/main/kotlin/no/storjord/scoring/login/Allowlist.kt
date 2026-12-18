package no.storjord.scoring.login

/** The emails of the Google accounts allowed to log in, matched ignoring letter case (R7). */
class Allowlist(emails: Collection<String>) {
	private val emails = emails.map { it.lowercase() }.toSet()

	operator fun contains(email: String?) = email?.lowercase() in emails
}
