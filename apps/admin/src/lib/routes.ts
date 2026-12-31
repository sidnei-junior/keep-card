/** Where the admin opens: registering purchases is the most frequent task. */
export const homePath = "/purchases";

export const loginPath = "/login";

/**
 * Login after the API rejected the session. The proxy clears the cookie here; plain `/login` would send a visitor who
 * still has one back to the panel, in an endless loop.
 */
export const sessionExpiredPath = `${loginPath}?session=expired`;
