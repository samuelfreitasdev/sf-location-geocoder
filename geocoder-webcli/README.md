**English** | [Português](README.pt-BR.md)

# geocoder-webcli

Web client (SPA) of the geocoder: Vue 3, Vite, Tailwind CSS 4 + daisyUI 5, Leaflet maps and ApexCharts.
It is built by Gradle and served by `geocoder-app`.

```shell
npm run dev          # dev server on :3000, proxies /api and /ws to API_TARGET (default http://localhost:8080)
npm run build        # type-check + production bundle
npm test             # vitest (utilities, i18n and the API contract)
npm run lint         # eslint (flat config), npm run format for prettier
npm run generate-ts-api   # regenerate src/api/generated/api.d.ts from the running backend (API_DOCS_URL to change)
```

`src/api/generated/api.d.ts` is generated: do not edit it by hand. After an intended API change see
`ApiContractTest` in `geocoder-app`.

Languages: English is the default and Portuguese is optional. Every visible text goes through `t()` in `src/i18n.ts`,
with the key in both `en` and `pt`.
