package no.storjord.scoring.acceptance

import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import java.util.UUID

private val json = JsonMapper.builder().build()

/**
 * One browser talking to the API over real HTTP. It keeps cookies by hand, so a
 * test can see each Set-Cookie header and choose which cookies to send.
 *
 * CSRF works as for the frontend: the XSRF-TOKEN cookie comes on any response,
 * and every call except GET sends it back in the X-XSRF-TOKEN header.
 */
class Api(port: Int) {
	private val base = URI.create("http://localhost:$port")
	private val http = HttpClient.newHttpClient()

	/** The session cookie as `name=value`, or null before login. */
	var sessionCookie: String? = null
	private var csrfToken: String? = null

	fun get(path: String) = send("GET", path)

	fun post(path: String, body: Any? = null, csrfHeader: Boolean = true) =
		send("POST", path, body, csrfHeader)

	fun login(username: String, password: String, csrfHeader: Boolean = true): Response {
		val response = post("/api/login", mapOf("username" to username, "password" to password), csrfHeader)
		response.sessionCookie()?.let { sessionCookie = it }
		return response
	}

	fun logout() = post("/api/logout")

	fun send(method: String, path: String, body: Any? = null, csrfHeader: Boolean = true): Response {
		if (method != "GET" && csrfToken == null) {
			// Any response sets the cookie, a 401 included.
			get("/api/competitions/${UUID.randomUUID()}")
			checkNotNull(csrfToken) { "No XSRF-TOKEN cookie came back" }
		}
		val request = HttpRequest.newBuilder(base.resolve(path))
			.method(method, body?.let { BodyPublishers.ofString(json.writeValueAsString(it)) } ?: BodyPublishers.noBody())
		if (body != null) request.header("Content-Type", "application/json")
		val cookies = listOfNotNull(sessionCookie, csrfToken?.let { "XSRF-TOKEN=$it" })
		if (cookies.isNotEmpty()) request.header("Cookie", cookies.joinToString("; "))
		if (method != "GET" && csrfHeader) request.header("X-XSRF-TOKEN", csrfToken)

		val response = Response(http.send(request.build(), BodyHandlers.ofString()))
		// The token can change, for example at login. An empty value clears it.
		response.cookieValue("XSRF-TOKEN")?.let { csrfToken = it.ifEmpty { null } }
		return response
	}
}

class Response(private val response: HttpResponse<String>) {
	val status: Int get() = response.statusCode()
	val body: String get() = response.body()
	val location: String? get() = response.headers().firstValue("Location").orElse(null)

	fun json(): JsonNode = json.readTree(body)

	/** Every Set-Cookie header, whole, with its attributes. */
	fun setCookies(): List<String> = response.headers().allValues("Set-Cookie")

	/** The Set-Cookie header of the session cookie: any cookie but XSRF-TOKEN. */
	fun sessionSetCookie(): String? = setCookies().firstOrNull { !it.startsWith("XSRF-TOKEN=") }

	/** The session cookie as `name=value`. */
	fun sessionCookie(): String? = sessionSetCookie()?.substringBefore(';')

	fun cookieValue(name: String): String? =
		setCookies().firstOrNull { it.startsWith("$name=") }?.substringBefore(';')?.substringAfter('=')
}
