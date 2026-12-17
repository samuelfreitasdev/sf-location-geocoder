import { beforeEach, describe, expect, it } from 'vitest'
import { MESSAGES, locale, setLocale, t } from './i18n'

describe('i18n', () => {
	beforeEach(() => setLocale('en'))

	it('translates and interpolates parameters', () => {
		expect(t('nav.problems')).toBe('Problems')
		expect(t('problems.subtitle', { n: 3 })).toContain('3 in total')
		setLocale('pt')
		expect(t('nav.problems')).toBe('Problemas')
		expect(t('problems.subtitle', { n: 3 })).toContain('3 no total')
	})

	it('has the same keys and placeholders in every language', () => {
		const shape = (messages: Record<string, string>) =>
			Object.entries(messages)
				.map(([key, text]) => `${key}:${(text.match(/\{\w+\}/g) ?? []).sort().join()}`)
				.sort()
		expect(shape(MESSAGES.pt)).toEqual(shape(MESSAGES.en))
	})

	it('keeps unknown placeholders visible instead of printing undefined', () => {
		expect(t('problems.deleteMessage', { name: 'x' })).toContain('{id}')
	})

	it('persists the choice and sets the document language', () => {
		setLocale('pt')
		expect(locale.value).toBe('pt')
		expect(localStorage.getItem('geocoder.locale')).toBe('pt')
		expect(document.documentElement.lang).toBe('pt')
	})
})
