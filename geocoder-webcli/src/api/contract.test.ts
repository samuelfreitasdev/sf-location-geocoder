// @vitest-environment node
import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

/**
 * `contract.json` is the REST contract as the backend serves it (written by the backend's ApiContractTest). The
 * generated `api.d.ts` must describe exactly that, otherwise the client was not regenerated after an API change.
 */
const contract = JSON.parse(readFileSync(new URL('./contract.json', import.meta.url), 'utf8')) as {
	endpoints: string[]
	schemas: Record<string, string[]>
}
const lines = readFileSync(new URL('./generated/api.d.ts', import.meta.url), 'utf8').split('\n')

/** Lines of the first `{ ... }` block that starts at a line matching `start` and closes at indentation `indent`. */
function block(start: RegExp, indent: string): string[] {
	const from = lines.findIndex((l) => start.test(l))
	if (from < 0) return []
	const to = lines.findIndex((l, i) => i > from && l === `${indent}}`)
	return lines.slice(from + 1, to)
}

function generatedEndpoints(): string[] {
	const out: string[] = []
	let path = ''
	for (const line of block(/^export interface paths \{/, '')) {
		const p = line.match(/^\t'(.+)': \{$/)
		if (p) path = p[1]
		const m = line.match(/^\t\t(get|put|post|delete|patch):/)
		if (m) out.push(`${m[1].toUpperCase()} ${path}`)
	}
	return out.sort()
}

function generatedSchemas(): Record<string, string[]> {
	const out: Record<string, string[]> = {}
	let name = ''
	for (const line of block(/^\tschemas: \{/, '\t')) {
		const s = line.match(/^\t\t(\w+): \{$/)
		if (s) {
			name = s[1]
			out[name] = []
		}
		const p = line.match(/^\t\t\t(\w+)(\??): /)
		if (p && name) out[name].push(`${p[1]}${p[2]}`)
	}
	for (const key of Object.keys(out)) out[key].sort()
	return out
}

describe('api contract', () => {
	it('api.d.ts has every endpoint of the contract and no other', () => {
		expect(generatedEndpoints()).toEqual(contract.endpoints)
	})

	it('api.d.ts has every schema property of the contract, with the same optionality', () => {
		expect(generatedSchemas()).toEqual(contract.schemas)
	})
})
