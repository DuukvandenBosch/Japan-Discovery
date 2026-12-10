<script setup lang="ts">
import { Lock } from 'lucide-vue-next'
import type { PublicProfile } from '@/api/types'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { formatDate } from '@/lib/format'

defineProps<{ profile: PublicProfile }>()
</script>

<template>
  <header class="hero">
    <UserAvatar :name="profile.displayName" :size="88" class="hero__avatar" />
    <div class="hero__text">
      <h1>{{ profile.displayName }}</h1>
      <p class="hero__handle">
        @{{ profile.handle }} · joined {{ formatDate(profile.joinedAt) }}
        <span v-if="!profile.profilePublic" class="hero__private"
          ><Lock :size="12" aria-hidden="true" /> Private profile</span
        >
      </p>
      <p v-if="profile.bio" class="hero__bio">{{ profile.bio }}</p>
      <slot />
    </div>
    <dl class="hero__stats">
      <div>
        <dt>Saved</dt>
        <dd>{{ profile.stats.saved }}</dd>
      </div>
      <div>
        <dt>Been there</dt>
        <dd>{{ profile.stats.visited }}</dd>
      </div>
      <div>
        <dt>Reviews</dt>
        <dd>{{ profile.stats.reviews }}</dd>
      </div>
      <div>
        <dt>Collections</dt>
        <dd>{{ profile.stats.publicCollections }}</dd>
      </div>
    </dl>
  </header>
</template>

<style scoped>
.hero {
  display: grid;
  gap: var(--space-5);
  padding: var(--space-6) var(--space-5);
  border-radius: var(--radius-xl);
  color: #fff;
  background:
    radial-gradient(circle at 100% 0%, rgb(255 194 61 / 0.55), transparent 40%),
    linear-gradient(160deg, var(--color-night-2), var(--color-night));
}
.hero__avatar {
  box-shadow: 0 0 0 4px var(--color-sun);
}
.hero__text {
  display: grid;
  justify-items: start;
  gap: var(--space-2);
}
.hero h1 {
  font-size: var(--text-2xl);
  font-weight: 800;
}
.hero__handle {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  color: rgb(255 255 255 / 0.7);
  font-weight: var(--weight-semibold);
}
.hero__private {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 9px;
  border-radius: var(--radius-pill);
  background: rgb(255 255 255 / 0.12);
  font-size: var(--text-xs);
}
.hero__bio {
  max-width: 560px;
  white-space: pre-line;
}
.hero__stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-2);
  margin: 0;
}
.hero__stats div {
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: rgb(255 255 255 / 0.08);
  text-align: center;
}
.hero__stats dt {
  color: rgb(255 255 255 / 0.6);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
.hero__stats dd {
  margin: 0;
  font-family: var(--font-display);
  font-size: var(--text-2xl);
  font-weight: 800;
  color: var(--color-sun);
}
@media (min-width: 900px) {
  .hero {
    grid-template-columns: auto minmax(0, 1fr) minmax(0, 420px);
    align-items: center;
  }
}
</style>
