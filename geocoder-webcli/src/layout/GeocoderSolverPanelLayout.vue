<template>
	<!-- mobile: stacked; desktop: sticky side panel + content -->
	<div class="grid gap-4 lg:grid-cols-[22rem_minmax(0,1fr)] xl:grid-cols-[26rem_minmax(0,1fr)]">
		<aside class="lg:sticky lg:top-20 lg:max-h-[calc(100vh-6rem)] lg:self-start lg:overflow-y-auto">
			<slot name="menu"></slot>
		</aside>
		<section class="min-w-0">
			<slot name="main"></slot>
		</section>
	</div>
</template>
