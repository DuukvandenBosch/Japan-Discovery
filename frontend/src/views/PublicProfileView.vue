<script setup lang="ts">
import { computed, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useRoute } from 'vue-router'
import { UserRound } from 'lucide-vue-next'
import { communityApi } from '@/api/endpoints'
import CollectionCard from '@/components/collection/CollectionCard.vue'
import ProfileHero from '@/components/community/ProfileHero.vue'
import ReviewCard from '@/components/review/ReviewCard.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import { setPageTitle } from '@/router'

const route = useRoute()
const handle = computed(() => String(route.params.handle))

const {
  data: profile,
  isPending,
  isError
} = useQuery({
  queryKey: computed(() => ['profile', handle.value]),
  queryFn: () => communityApi.profile(handle.value)
})
watch(profile, (p) => p && setPageTitle(p.displayName))
</script>

<template>
  <div v-if="isPending" class="loading" aria-busy="true">Loading profile…</div>
  <EmptyState
    v-else-if="isError || !profile"
    :icon="UserRound"
    title="Profile not available"
    description="This traveller's profile is private, or the handle doesn't exist."
  >
    <BaseButton :to="{ name: 'community' }">Back to Community</BaseButton>
  </EmptyState>
  <div v-else class="stack-lg">
    <FormAlert
      v-if="profile.mine && !profile.profilePublic"
      tone="info"
      message="Your profile is private – only you can see this page. Make it public in your profile settings."
    />
    <ProfileHero :profile="profile">
      <BaseButton
        v-if="profile.mine"
        :to="{ name: 'profile', query: { tab: 'settings' } }"
        variant="secondary"
        size="sm"
      >
        Edit profile
      </BaseButton>
    </ProfileHero>

    <section>
      <h2 class="section-title">Public collections</h2>
      <div v-if="profile.collections.length" class="card-grid">
        <CollectionCard v-for="c in profile.collections" :key="c.id" :collection="c" />
      </div>
      <p v-else class="muted">No public collections yet.</p>
    </section>

    <section>
      <h2 class="section-title">Reviews</h2>
      <div v-if="profile.reviews.length" class="reviews">
        <ReviewCard v-for="review in profile.reviews" :key="review.id" :review="review" show-place />
      </div>
      <p v-else class="muted">No reviews yet.</p>
    </section>
  </div>
</template>

<style scoped>
.loading {
  padding: var(--space-8);
  text-align: center;
  color: var(--color-ink-muted);
}
.stack-lg {
  display: grid;
  gap: var(--space-7);
}
.reviews {
  columns: 340px;
  column-gap: var(--space-4);
}
.reviews > * {
  margin-bottom: var(--space-4);
  break-inside: avoid;
}
</style>
