export const problemsUrl = (page: string, size: string, q: string) =>
	`/api/problems?${new URLSearchParams({ page, size, q })}`
