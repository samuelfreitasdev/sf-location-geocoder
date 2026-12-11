import { createRouter, createWebHistory } from 'vue-router'
import GeocoderProblems from '../views/GeocoderProblems/GeocoderProblems.vue'
import ProblemEditor from '../views/GeocoderProblems/ProblemEditor.vue'
import SolverEvaluation from '../views/Evaluation/SolverEvaluation.vue'
import NotFound from '../views/NotFound.vue'
import GeocoderSolver from '../views/GeocoderSolver/GeocoderSolver.vue'

const router = createRouter({
	history: createWebHistory(),
	routes: [
		{ path: '/', component: GeocoderProblems },
		// ids are numeric: anything else falls through to the not-found page
		{ path: '/solve/:id(\\d+)', component: GeocoderSolver },
		{ path: '/evaluation', component: SolverEvaluation },
		{ path: '/problem/new', component: ProblemEditor, props: { mode: 'create' } },
		{ path: '/problem/:id(\\d+)/edit', component: ProblemEditor, props: { mode: 'update' } },
		{ path: '/problem/:id(\\d+)/copy', component: ProblemEditor, props: { mode: 'copy' } },
		{ path: '/:pathMatch(.*)*', component: NotFound },
	],
	scrollBehavior: (_to, _from, saved) => saved ?? { top: 0 },
})

export default router
