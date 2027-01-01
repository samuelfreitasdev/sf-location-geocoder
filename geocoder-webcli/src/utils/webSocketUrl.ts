/** `ws:` for a page served over `http:`, `wss:` over `https:` (browsers block `ws:` there). */
export const webSocketUrl = (path: string, page: Pick<Location, 'protocol' | 'host'>) =>
	`${page.protocol.replace('http', 'ws')}//${page.host}${path}`
