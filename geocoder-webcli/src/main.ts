import { createApp, defineAsyncComponent } from 'vue'
import { addIcons, OhVueIcon } from 'oh-vue-icons'
import { MdAddcircle, MdClose, MdContentcopy, MdDeleteoutline, MdEditTwotone, MdSearch } from 'oh-vue-icons/icons/md'
import { FaGithub } from 'oh-vue-icons/icons/fa'

import './app.css'
import App from './App.vue'
import router from './router'
import { i18nPlugin } from './i18n'

const VueApexCharts = defineAsyncComponent(() => import('vue3-apexcharts'))

addIcons(FaGithub, MdAddcircle, MdClose, MdContentcopy, MdDeleteoutline, MdEditTwotone, MdSearch)

createApp(App)
	.use(router)
	.use(i18nPlugin)
	.component('apexchart', VueApexCharts)
	.component('v-icon', OhVueIcon)
	.mount('#app')
