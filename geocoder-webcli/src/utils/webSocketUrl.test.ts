import { describe, expect, it } from 'vitest'
import { webSocketUrl } from './webSocketUrl'

describe('webSocketUrl', () => {
	it.each([
		['http:', 'ws://host:8080/ws/a'],
		['https:', 'wss://host:8080/ws/a'],
	])('follows a page served over %s', (protocol, expected) => {
		expect(webSocketUrl('/ws/a', { protocol, host: 'host:8080' })).toBe(expected)
	})
})
