<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { BookOpen, ExternalLink, Globe, Lock, LogOut } from 'lucide-vue-next'
import { communityApi, journalApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import ProfileHero from '@/components/community/ProfileHero.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import StarRating from '@/components/ui/StarRating.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { useToast } from '@/composables/useToast'
import { formatDate } from '@/lib/format'
import { useAuthStore } from '@/stores/auth'

type Tab = 'journal' | 'settings'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const client = useQueryClient()
const toast = useToast()

const tab = computed({
  get: (): Tab => (route.query.tab === 'settings' ? 'settings' : 'journal'),
  set: (value: Tab) => void router.replace({ query: { tab: value === 'journal' ? undefined : value } })
})

const handle = computed(() => auth.user?.handle ?? '')
const { data: profile } = useQuery({
  queryKey: computed(() => ['profile', handle.value]),
  queryFn: () => communityApi.profile(handle.value),
  enabled: computed(() => !!handle.value)
})
const { data: history, isPending: historyPending } = useQuery({
  queryKey: ['journal', 'history'],
  queryFn: journalApi.history
})

// ---- settings
const displayName = ref('')
const bio = ref('')
const profilePublic = ref(false)
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)
const signingOut = ref(false)

watch(
  () => auth.user,
  (user) => {
    displayName.value = user?.displayName ?? ''
    bio.value = user?.bio ?? ''
    profilePublic.value = user?.profilePublic ?? false
  },
  { immediate: true }
)

async function saveSettings() {
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  try {
    const session = await communityApi.updateProfile({
      displayName: displayName.value.trim(),
      bio: bio.value,
      profilePublic: profilePublic.value
    })
    auth.user = session.user
    await client.invalidateQueries({ queryKey: ['profile'] })
    toast.success('Profile saved')
  } catch (e) {
    const apiError = toApiError(e)
    fieldErrors.value = apiError.fieldErrors
    error.value = Object.keys(apiError.fieldErrors).length ? '' : apiError.message
  } finally {
    saving.value = false
  }
}

async function signOut() {
  signingOut.value = true
  try {
    await auth.logout()
  } finally {
    client.clear()
    signingOut.value = false
    await router.push({ name: 'discover' })
  }
}
</script>

<template>
  <div class="profile">
    <ProfileHero v-if="profile" :profile="profile">
      <BaseButton :to="{ name: 'user', params: { handle: profile.handle } }" variant="secondary" size="sm">
        <ExternalLink :size="15" aria-hidden="true" /> View public profile
      </BaseButton>
    </ProfileHero>

    <SegmentedControl
      v-model="tab"
      label="Profile sections"
      :options="[
        { value: 'journal', label: 'Travel journal' },
        { value: 'settings', label: 'Settings' }
      ]"
    />

    <section v-if="tab === 'journal'">
      <p v-if="historyPending" class="muted">Loading your journal…</p>
      <EmptyState
        v-else-if="!history?.length"
        :icon="BookOpen"
        title="Your journal is empty"
        description="Log a visit on any bucket-list item to start your travel diary. It stays private."
      >
        <BaseButton :to="{ name: 'bucket-list' }">Open your bucket list</BaseButton>
      </EmptyState>
      <ol v-else class="journal">
        <li v-for="visit in history" :key="visit.id" class="entry">
          <PlacePhoto
            :src="visit.photos[0]?.url ?? visit.place?.photoUrl"
            :category-id="visit.place?.categoryId"
            ratio="1 / 1"
            class="entry__photo"
          />
          <div class="entry__text">
            <p class="entry__date">{{ formatDate(visit.visitedOn, 'long') }}</p>
            <RouterLink :to="{ name: 'bucket-item', params: { id: visit.itemId } }" class="entry__title">
              {{ visit.itemTitle }}
            </RouterLink>
            <StarRating v-if="visit.rating" :model-value="visit.rating" readonly :size="14" />
            <p v-if="visit.notes" class="entry__notes">{{ visit.notes }}</p>
            <p v-if="visit.photos.length" class="subtle">
              {{ visit.photos.length }} photo{{ visit.photos.length > 1 ? 's' : '' }}
            </p>
          </div>
        </li>
      </ol>
    </section>

    <section v-else class="settings">
      <form class="panel" @submit.prevent="saveSettings">
        <h2>Profile</h2>
        <FormAlert v-if="error" :message="error" />
        <TextField v-model="displayName" label="Name" :maxlength="80" :error="fieldErrors.displayName" required />
        <TextArea
          v-model="bio"
          label="Bio"
          :rows="3"
          :maxlength="300"
          hint="Up to 300 characters."
          :error="fieldErrors.bio"
        />
        <fieldset class="privacy">
          <legend>Who can see your profile?</legend>
          <label class="option" :class="{ 'option--on': !profilePublic }">
            <input v-model="profilePublic" type="radio" :value="false" />
            <Lock :size="18" aria-hidden="true" />
            <span
              ><strong>Only me</strong
              ><span class="subtle"
                >Your reviews still show on place pages, but your profile page is hidden.</span
              ></span
            >
          </label>
          <label class="option" :class="{ 'option--on': profilePublic }">
            <input v-model="profilePublic" type="radio" :value="true" />
            <Globe :size="18" aria-hidden="true" />
            <span
              ><strong>Everyone</strong
              ><span class="subtle">Shows your name, bio, stats, public collections and reviews.</span></span
            >
          </label>
        </fieldset>
        <BaseButton type="submit" :loading="saving">Save profile</BaseButton>
      </form>
      <div class="panel">
        <h2>Account</h2>
        <p class="muted">
          Signed in as <strong>{{ auth.user?.email }}</strong> (@{{ auth.user?.handle }}).
        </p>
        <BaseButton variant="danger" :loading="signingOut" @click="signOut"
          ><LogOut :size="16" aria-hidden="true" /> Sign out</BaseButton
        >
      </div>
    </section>
  </div>
</template>

<style scoped>
.profile {
  display: grid;
  gap: var(--space-5);
}
.journal {
  display: grid;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
}
.entry {
  display: flex;
  gap: var(--space-4);
  padding: var(--space-3);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.entry__photo {
  flex: none;
  width: 96px;
  height: 96px;
  border-radius: var(--radius-md);
}
.entry__text {
  display: grid;
  align-content: start;
  justify-items: start;
  gap: 3px;
  min-width: 0;
}
.entry__date {
  color: var(--color-primary);
  font-size: var(--text-xs);
  font-weight: 800;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.entry__title {
  font-family: var(--font-display);
  font-size: var(--text-lg);
  font-weight: var(--weight-bold);
}
.entry__notes {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.settings {
  display: grid;
  gap: var(--space-4);
  max-width: 640px;
}
.panel {
  display: grid;
  gap: var(--space-4);
  justify-items: stretch;
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.panel > :deep(.btn) {
  justify-self: start;
}
.panel h2 {
  font-size: var(--text-xl);
}
.privacy {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  border: 0;
}
.privacy legend {
  margin-bottom: 6px;
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.option {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.option > span {
  display: grid;
}
.option--on {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}
.option input {
  margin-top: 4px;
  accent-color: var(--color-primary);
}
</style>
