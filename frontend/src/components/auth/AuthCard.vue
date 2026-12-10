<script setup lang="ts">
defineProps<{ title: string; subtitle?: string }>()
</script>

<template>
  <div class="auth">
    <aside class="auth__aside" aria-hidden="true">
      <p class="auth__quote">Collect the places<br /><em>you'll remember.</em></p>
    </aside>
    <main class="auth__main">
      <div class="auth__card">
        <RouterLink :to="{ name: 'discover' }" class="auth__brand">wander<em>list</em></RouterLink>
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
  max-width: 400px;
  display: grid;
  gap: var(--space-5);
}
.auth__brand {
  font-weight: var(--weight-bold);
  font-size: 1.35rem;
  letter-spacing: -0.04em;
}
.auth__brand em,
.auth__quote em {
  font-family: var(--font-display);
  font-weight: var(--weight-medium);
}
.auth__brand em {
  color: var(--color-accent);
}
.auth__header {
  display: grid;
  gap: var(--space-2);
}
.auth__header h1 {
  font-size: var(--text-2xl);
}
.auth__header p {
  color: var(--color-ink-muted);
}
.auth__footer {
  font-size: var(--text-sm);
  color: var(--color-ink-muted);
}
.auth__footer :deep(a) {
  color: var(--color-accent);
  font-weight: var(--weight-medium);
}

@media (min-width: 900px) {
  .auth {
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  }
  .auth__aside {
    display: flex;
    align-items: flex-end;
    padding: var(--space-8);
    background:
      radial-gradient(circle at 20% 15%, rgb(255 255 255 / 0.14), transparent 45%),
      linear-gradient(160deg, var(--color-sage) 0%, #2f4a43 100%);
    color: var(--color-surface);
  }
  .auth__quote {
    font-size: clamp(2rem, 1rem + 2.5vw, 3.5rem);
    line-height: 1.05;
    letter-spacing: -0.03em;
  }
}
</style>
