package no.storjord.scoring.login

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.security.web.csrf.CsrfTokenRequestHandler
import java.util.function.Supplier

/**
 * Like Spring's SPA mode, but the token counts only in the X-XSRF-TOKEN header,
 * never as a form field. Another app on the host's shared domain can plant an
 * XSRF-TOKEN cookie it knows and post a form to us, but it can't set a header
 * on a call to another origin without CORS (ADR 0003).
 */
internal class HeaderOnlyCsrfTokenRequestHandler : CsrfTokenRequestHandler {

	// Nothing renders the token in a page, so it isn't kept as a request attribute.
	// Loading it now makes every response set the cookie for the frontend to read.
	override fun handle(request: HttpServletRequest, response: HttpServletResponse, csrfToken: Supplier<CsrfToken>) {
		csrfToken.get()
	}

	override fun resolveCsrfTokenValue(request: HttpServletRequest, csrfToken: CsrfToken): String? =
		request.getHeader(csrfToken.headerName)
}
