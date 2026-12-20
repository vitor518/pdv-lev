/**
 * O access token fica SOMENTE em memoria (nunca em localStorage/sessionStorage): um XSS nao consegue le-lo
 * do armazenamento. A sessao sobrevive a recarregamentos via refresh token em cookie HttpOnly.
 */
let accessToken: string | null = null

export const tokenStore = {
  get: () => accessToken,
  set: (token: string | null) => {
    accessToken = token
  },
}
