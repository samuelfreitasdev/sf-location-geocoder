import { computed, ref, type App } from 'vue'

export type Locale = 'pt' | 'en'
export const LOCALES: { code: Locale; label: string; flag: string }[] = [
	{ code: 'pt', label: 'Português', flag: 'PT' },
	{ code: 'en', label: 'English', flag: 'EN' },
]

const STORAGE_KEY = 'geocoder.locale'

function initialLocale(): Locale {
	const saved = localStorage.getItem(STORAGE_KEY)
	if (saved === 'pt' || saved === 'en') return saved
	return navigator.language?.toLowerCase().startsWith('pt') ? 'pt' : 'en'
}

export const locale = ref<Locale>(initialLocale())

const messages = {
	pt: {
		'nav.problems': 'Problemas',
		'nav.new': 'Novo problema',
		'nav.newShort': 'Novo',
		'nav.theme': 'Alternar tema',
		'nav.language': 'Idioma',
		'common.cancel': 'Cancelar',
		'common.save': 'Salvar',
		'common.delete': 'Excluir',
		'common.edit': 'Editar',
		'common.copy': 'Copiar',
		'common.clear': 'Limpar',
		'common.close': 'Fechar',
		'common.loadError': 'Falha ao carregar os dados',
		'common.points': '{n} pontos',
		'common.noName': '(sem nome)',
		'notFound.title': 'Página não encontrada',
		'notFound.text': 'O endereço não existe ou o problema foi removido.',
		'notFound.back': 'Voltar aos problemas',
		'problems.title': 'Problemas',
		'problems.subtitle': '{n} no total · escolha um para rodar os solvers e comparar',
		'problems.search': 'Buscar por nome…',
		'problems.id': 'Id',
		'problems.name': 'Nome',
		'problems.points': 'Pontos',
		'problems.runs': 'Execuções',
		'problems.status': 'Status',
		'problems.actions': 'Ações',
		'problems.solve': 'Resolver',
		'problems.empty': 'Nenhum problema encontrado.',
		'problems.perPage': 'Por página',
		'problems.cardMeta': '#{id} · {points} pontos · {runs} execuções',
		'problems.status.enqueued': 'Na fila',
		'problems.status.running': 'Executando',
		'problems.status.idle': 'Ocioso',
		'problems.deleteTitle': 'Excluir problema',
		'problems.deleteMessage': 'Excluir “{name}” (id {id})? Isso não pode ser desfeito.',
		'problems.deleteError': 'Não foi possível excluir: {name}',
		'editor.create': 'Novo problema',
		'editor.update': 'Editar problema',
		'editor.copy': 'Copiar problema',
		'editor.name': 'Nome',
		'editor.points': 'Pontos ({n})',
		'editor.add': 'Adicionar',
		'editor.hint': 'Clique no mapa ou busque um endereço para adicionar pontos.',
		'editor.latitude': 'Latitude',
		'editor.longitude': 'Longitude',
		'editor.removePoint': 'Remover ponto',
		'editor.noPoints': 'Nenhum ponto ainda.',
		'editor.saved': 'Problema salvo',
		'editor.saveError': 'Não foi possível salvar o problema',
		'address.placeholder': 'Buscar endereço no mundo todo…',
		'address.search': 'Buscar',
		'address.none': 'Nenhum endereço encontrado.',
		'address.error': 'Falha na busca de endereços.',
		'address.addPoint': 'Adicionar como ponto',
		'solver.back': '← Problemas',
		'solver.live': 'ao vivo',
		'solver.offline': 'desconectado',
		'solver.solver': 'Solver',
		'solver.solve': 'Resolver',
		'solver.stop': 'Parar',
		'solver.result': 'Resultado',
		'solver.confidence': 'Confiança',
		'solver.inliers': 'Inliers',
		'solver.radius': 'Raio 95%',
		'solver.time': 'Tempo',
		'solver.observed': 'Pontos observados ({n})',
		'compare.title': 'Comparação de solvers',
		'compare.consensus': 'Consenso (mediana): {coord} · {n} pontos',
		'compare.runAll': 'Rodar todos',
		'compare.showOnMap': 'Ver no mapa',
		'compare.empty': 'Nenhum solver executado ainda. Use “Rodar todos” para executar todos e comparar.',
		'compare.tabTable': 'Tabela',
		'compare.tabCharts': 'Gráficos',
		'compare.best': 'Mais próximo do consenso',
		'compare.collapse': 'Recolher',
		'compare.expand': 'Expandir',
		'compare.deltaConsensus': 'Δ consenso',
		'compare.deltaMean': 'Δ média',
		'compare.tipConsensus': 'Distância até a mediana das estimativas de todos os solvers',
		'compare.tipMean': 'Distância até a média simples dos pontos observados',
		'compare.tipConfidence': 'Definida por cada solver; compare com cautela entre métodos diferentes',
		'compare.tipRadius': 'Incerteza estimada (só solvers probabilísticos informam)',
		'compare.tipTime': 'Tempo de execução do solver',
		'compare.show': 'Mostrar {solver} no mapa',
		'compare.status': 'Status',
		'compare.chartDistance': 'Distância ao consenso',
		'compare.chartTime': 'Tempo de execução',
	},
	en: {
		'nav.problems': 'Problems',
		'nav.new': 'New problem',
		'nav.newShort': 'New',
		'nav.theme': 'Toggle theme',
		'nav.language': 'Language',
		'common.cancel': 'Cancel',
		'common.save': 'Save',
		'common.delete': 'Delete',
		'common.edit': 'Edit',
		'common.copy': 'Copy',
		'common.clear': 'Clear',
		'common.close': 'Close',
		'common.loadError': 'Failed to load data',
		'common.points': '{n} points',
		'common.noName': '(unnamed)',
		'notFound.title': 'Page not found',
		'notFound.text': 'The address does not exist or the problem was removed.',
		'notFound.back': 'Back to problems',
		'problems.title': 'Problems',
		'problems.subtitle': '{n} in total · pick one to run the solvers and compare',
		'problems.search': 'Search by name…',
		'problems.id': 'Id',
		'problems.name': 'Name',
		'problems.points': 'Points',
		'problems.runs': 'Runs',
		'problems.status': 'Status',
		'problems.actions': 'Actions',
		'problems.solve': 'Solve',
		'problems.empty': 'No problems found.',
		'problems.perPage': 'Per page',
		'problems.cardMeta': '#{id} · {points} points · {runs} runs',
		'problems.status.enqueued': 'Queued',
		'problems.status.running': 'Running',
		'problems.status.idle': 'Idle',
		'problems.deleteTitle': 'Delete problem',
		'problems.deleteMessage': 'Delete “{name}” (id {id})? This cannot be undone.',
		'problems.deleteError': 'Could not delete: {name}',
		'editor.create': 'New problem',
		'editor.update': 'Edit problem',
		'editor.copy': 'Copy problem',
		'editor.name': 'Name',
		'editor.points': 'Points ({n})',
		'editor.add': 'Add',
		'editor.hint': 'Click the map or search an address to add points.',
		'editor.latitude': 'Latitude',
		'editor.longitude': 'Longitude',
		'editor.removePoint': 'Remove point',
		'editor.noPoints': 'No points yet.',
		'editor.saved': 'Problem saved',
		'editor.saveError': 'Could not save the problem',
		'address.placeholder': 'Search an address worldwide…',
		'address.search': 'Search',
		'address.none': 'No address found.',
		'address.error': 'Address search failed.',
		'address.addPoint': 'Add as point',
		'solver.back': '← Problems',
		'solver.live': 'live',
		'solver.offline': 'offline',
		'solver.solver': 'Solver',
		'solver.solve': 'Solve',
		'solver.stop': 'Stop',
		'solver.result': 'Result',
		'solver.confidence': 'Confidence',
		'solver.inliers': 'Inliers',
		'solver.radius': '95% radius',
		'solver.time': 'Time',
		'solver.observed': 'Observed points ({n})',
		'compare.title': 'Solver comparison',
		'compare.consensus': 'Consensus (median): {coord} · {n} points',
		'compare.runAll': 'Run all',
		'compare.showOnMap': 'Show on map',
		'compare.empty': 'No solver has run yet. Use “Run all” to run them all and compare.',
		'compare.tabTable': 'Table',
		'compare.tabCharts': 'Charts',
		'compare.best': 'Closest to the consensus',
		'compare.collapse': 'Collapse',
		'compare.expand': 'Expand',
		'compare.deltaConsensus': 'Δ consensus',
		'compare.deltaMean': 'Δ mean',
		'compare.tipConsensus': 'Distance to the median of every solver estimate',
		'compare.tipMean': 'Distance to the plain mean of the observed points',
		'compare.tipConfidence': 'Defined by each solver; compare with care across different methods',
		'compare.tipRadius': 'Estimated uncertainty (only probabilistic solvers report it)',
		'compare.tipTime': 'Solver run time',
		'compare.show': 'Show {solver} on the map',
		'compare.status': 'Status',
		'compare.chartDistance': 'Distance to consensus',
		'compare.chartTime': 'Run time',
	},
} as const

export type MessageKey = keyof (typeof messages)['pt']

export function t(key: MessageKey, params: Record<string, string | number> = {}): string {
	const text: string = messages[locale.value][key] ?? messages.en[key] ?? key
	return text.replace(/\{(\w+)\}/g, (_, name) => String(params[name] ?? `{${name}}`))
}

export function setLocale(next: Locale) {
	locale.value = next
	localStorage.setItem(STORAGE_KEY, next)
	document.documentElement.lang = next
}

export const i18nPlugin = {
	install(app: App) {
		document.documentElement.lang = locale.value
		app.config.globalProperties.$t = t
	},
}

/** BCP 47 tag, e.g. for Nominatim's accept-language. */
export const localeTag = computed(() => locale.value)

declare module 'vue' {
	interface ComponentCustomProperties {
		$t: typeof t
	}
}
