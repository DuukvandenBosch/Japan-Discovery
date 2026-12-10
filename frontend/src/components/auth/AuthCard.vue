<script setup lang="ts">
import BrandMark from '@/components/BrandMark.vue'

defineProps<{ title: string; subtitle?: string }>()
</script>

<template>
  <div class="auth">
    <aside class="auth__aside" aria-hidden="true">
      <BrandMark light />
      <div class="auth__pitch">
        <p class="auth__kicker">Discover · Save · Plan · Remember</p>
        <p class="auth__quote">Your whole travel wish list, <span>finally in one place.</span></p>
      </div>
      <ul class="auth__pins">
        <li style="--c: #7c3aed">Temples</li>
        <li style="--c: #ea580c">Street food</li>
        <li style="--c: #16a34a">Hikes</li>
        <li style="--c: #0284c7">Workshops</li>
        <li style="--c: #ca8a04">Festivals</li>
      </ul>
    </aside>
    <main class="auth__main">
      <div class="auth__card">
        <BrandMark class="auth__brand" />
        <header class="auth__header">
          <h1>{{ title }}</h1>
          <p v-if="subtitle">{{ subtitle }}</p>
        </header>
        <slot />
        <footer v-if="$slots.footer" class="auth__footer">
          <slot name="footer" />
        </footer>
      </div>
    </main>
  </div>
</template>

<style scoped>
.auth {
  min-height: 100vh;
  display: grid;
}
.auth__aside {
  display: none;
}
.auth__main {
  display: grid;
  place-items: center;
  padding: var(--space-6) var(--space-4);
}
.auth__card {
  width: 100%;
  max-width: 420px;
  display: grid;
  gap: var(--space-5);
  padding: var(--space-6);
  border-radius: var(--radius-xl);
  background: var(--color-surface);
  box-shadow: var(--shadow-md);
}
.auth__header {
  display: grid;
  gap: var(--space-2);
}
.auth__header h1 {
  font-size: var(--text-2xl);
  font-weight: 800;
}
.auth__header p {
  color: var(--color-ink-muted);
}
.auth__footer {
  font-size: var(--text-sm);
  color: var(--color-ink-muted);
}
.auth__footer :deep(a) {
  color: var(--color-primary);
  font-weight: var(--weight-bold);
}

@media (min-width: 960px) {
  .auth {
    grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr);
  }
  .auth__brand {
    display: none;
  }
  .auth__aside {
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    gap: var(--space-6);
    padding: var(--space-7);
    overflow: hidden;
    color: #fff;
    background:
      radial-gradient(circle at 85% 12%, rgb(255 194 61 / 0.9) 0 70px, transparent 71px),
      radial-gradient(circle at 10% 110%, rgb(14 143 134 / 0.7), transparent 55%),
      linear-gradient(160deg, var(--color-night-2), var(--color-night));
  }
  .auth__kicker {
    margin-bottom: var(--space-4);
    color: var(--color-sun);
    font-size: var(--text-sm);
    font-weight: var(--weight-bold);
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }
  .auth__quote {
    max-width: 560px;
    font-family: var(--font-display);
    font-size: clamp(2.4rem, 1rem + 3vw, 4rem);
    font-weight: 800;
    line-height: 1;
    letter-spacing: -0.04em;
  }
  .auth__quote span {
    color: #5eead4;
  }
  .auth__pins {
    display: flex;
    flex-wrap: wrap;
    gap: var(--space-2);
    margin: 0;
    padding: 0;
    list-style: none;
  }
  .auth__pins li {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 8px 14px;
    border-radius: var(--radius-pill);
    background: rgb(255 255 255 / 0.08);
    border: 1px solid rgb(255 255 255 / 0.14);
    font-weight: var(--weight-bold);
    font-size: var(--text-sm);
  }
  .auth__pins li::before {
    content: '';
    width: 10px;
    height: 10px;
    border-radius: 50%;
    background: var(--c);
  }
}
</style>
