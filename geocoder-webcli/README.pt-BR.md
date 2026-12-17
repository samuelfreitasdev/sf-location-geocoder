[English](README.md) | **Português**

# geocoder-webcli

Cliente web (SPA) do geocoder: Vue 3, Vite, Tailwind CSS 4 + daisyUI 5, mapas Leaflet e ApexCharts. É compilado pelo
Gradle e servido pelo `geocoder-app`.

```shell
npm run dev          # servidor de desenvolvimento em :3000, com proxy de /api e /ws para API_TARGET (padrão http://localhost:8080)
npm run build        # checagem de tipos + bundle de produção
npm test             # vitest (utilitários, i18n e contrato da API)
npm run lint         # eslint (flat config); npm run format para o prettier
npm run generate-ts-api   # regenera src/api/generated/api.d.ts a partir do backend no ar (API_DOCS_URL troca a origem)
```

`src/api/generated/api.d.ts` é gerado: não edite à mão. Depois de uma mudança intencional na API, veja o
`ApiContractTest` no `geocoder-app`.

Idiomas: inglês é o padrão e português é opcional. Todo texto visível passa por `t()` em `src/i18n.ts`, com a chave em
`en` e `pt`.
