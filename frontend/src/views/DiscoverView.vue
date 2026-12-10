<script setup lang="ts">
import { Bookmark, CalendarRange, Compass, NotebookPen, Search } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const steps = [
  { icon: Compass, title: 'Discover', text: 'Search real places and experiences anywhere in the world.' },
  { icon: Bookmark, title: 'Save', text: 'Keep what catches your eye on your personal bucket list.' },
  { icon: CalendarRange, title: 'Plan', text: 'Turn saved places into flexible, day-by-day trips.' },
  { icon: NotebookPen, title: 'Remember', text: 'Mark places visited and keep notes, photos and ratings.' }
]
</script>

<template>
  <div class="discover">
    <section class="hero" aria-labelledby="hero-title">
      <p class="hero__eyebrow">Your travel bucket list</p>
      <h1 id="hero-title" class="hero__title">Find places<br /><em>worth the trip.</em></h1>

      <form class="search" role="search" @submit.prevent>
        <label for="discover-search" class="visually-hidden">Search places and activities</label>
        <Search :size="20" class="search__icon" aria-hidden="true" />
        <input
          id="discover-search"
          class="search__input"
          type="search"
          placeholder="Search places, food, experiences…"
          disabled
          aria-describedby="search-note"
        />
      </form>
      <p id="search-note" class="hero__note">Place search is on its way: it's the next thing being built.</p>

      <div v-if="!auth.user" class="hero__actions">
        <BaseButton :to="{ name: 'register' }">Start your bucket list</BaseButton>
        <BaseButton :to="{ name: 'login' }" variant="secondary">Sign in</BaseButton>
      </div>
    </section>

    <section class="steps" aria-label="How Wanderlist works">
      <article v-for="(step, index) in steps" :key="step.title" class="step">
        <span class="step__number">0{{ index + 1 }}</span>
        <component :is="step.icon" :size="22" :stroke-width="1.6" class="step__icon" aria-hidden="true" />
        <h2 class="step__title">{{ step.title }}</h2>
        <p class="step__text">{{ step.text }}</p>
      </article>
    </section>
  </div>
</template>

<style scoped>
.hero {
  display: grid;
  gap: var(--space-5);
  padding: var(--space-6) 0 var(--space-8);
  max-width: 760px;
}
.hero__eyebrow,
.step__number {
  color: var(--color-accent);
  text-transform: uppercase;
  letter-spacing: 0.14em;
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
.hero__title {
  font-size: var(--text-hero);
  line-height: 0.98;
  letter-spacing: -0.05em;
}
.hero__title em {
  font-family: var(--font-display);
  color: var(--color-sage);
}

.search {
  position: relative;
  max-width: 600px;
}
.search__icon {
  position: absolute;
  left: 1.1rem;
  top: 50%;
  transform: translateY(-50%);
  color: var(--color-ink-subtle);
}
.search__input {
  width: 100%;
  padding: 1rem 1.2rem 1rem 3.1rem;
  border: 1px solid var(--color-line-strong);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  box-shadow: var(--shadow-md);
}
.search__input:disabled {
  cursor: not-allowed;
}
.hero__note {
  margin-top: calc(-1 * var(--space-3));
  padding-left: var(--space-4);
  font-size: var(--text-xs);
  color: var(--color-ink-subtle);
}
.hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.steps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: var(--space-5);
  padding-top: var(--space-6);
  border-top: 1px solid var(--color-line);
}
.step {
  display: grid;
  gap: var(--space-2);
  align-content: start;
}
.step__icon {
  margin-top: var(--space-2);
  color: var(--color-sage);
}
.step__title {
  font-size: var(--text-lg);
}
.step__text {
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
</style>
