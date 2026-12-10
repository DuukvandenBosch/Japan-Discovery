<script setup lang="ts">
import { computed, ref } from 'vue'
import { UserPlus, X } from 'lucide-vue-next'
import { tripsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { TripDetail, TripMember } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { useToast } from '@/composables/useToast'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{ detail: TripDetail }>()
const emit = defineEmits<{ update: [detail: TripDetail]; left: [] }>()

const auth = useAuthStore()
const toast = useToast()
const handle = ref('')
const error = ref('')
const adding = ref(false)

const isOwner = computed(() => props.detail.trip.role === 'OWNER')

async function add() {
  const value = handle.value.trim().replace(/^@/, '')
  if (!value) return
  adding.value = true
  error.value = ''
  try {
    emit('update', await tripsApi.addMember(props.detail.trip.id, value))
    handle.value = ''
    toast.success(`@${value} can now edit this trip`)
  } catch (e) {
    error.value = toApiError(e).message
  } finally {
    adding.value = false
  }
}

async function remove(member: TripMember) {
  const self = member.handle === auth.user?.handle
  const question = self ? 'Leave this trip? You will lose access to it.' : `Remove @${member.handle} from this trip?`
  if (!window.confirm(question)) return
  try {
    await tripsApi.removeMember(props.detail.trip.id, member.handle)
    if (self) emit('left')
    else emit('update', await tripsApi.get(props.detail.trip.id))
  } catch (e) {
    toast.error(e)
  }
}
</script>

<template>
  <div class="members">
    <p class="muted">
      Everyone here can edit the itinerary and budget. Trips are never public – only members can see them.
    </p>
    <ul class="list">
      <li v-for="member in detail.members" :key="member.handle" class="member">
        <UserAvatar :name="member.displayName" :size="40" />
        <span class="member__text">
          <RouterLink :to="{ name: 'user', params: { handle: member.handle } }"
            ><strong>{{ member.displayName }}</strong></RouterLink
          >
          <span class="subtle">@{{ member.handle }}</span>
        </span>
        <span class="member__role">{{ member.role === 'OWNER' ? 'Organiser' : 'Editor' }}</span>
        <BaseButton
          v-if="member.role !== 'OWNER' && (isOwner || member.handle === auth.user?.handle)"
          variant="ghost"
          size="sm"
          @click="remove(member)"
        >
          <X :size="15" aria-hidden="true" />
          {{ member.handle === auth.user?.handle ? 'Leave' : 'Remove' }}
        </BaseButton>
      </li>
    </ul>
    <form v-if="isOwner" class="invite" @submit.prevent="add">
      <h3>Invite a travel buddy</h3>
      <p class="subtle">Enter their Wanderlist handle (they need an account).</p>
      <FormAlert v-if="error" :message="error" />
      <div class="invite__row">
        <label class="visually-hidden" for="invite-handle">Handle</label>
        <input
          id="invite-handle"
          v-model="handle"
          class="invite__input"
          placeholder="@handle"
          maxlength="31"
          autocomplete="off"
        />
        <BaseButton type="submit" :loading="adding"><UserPlus :size="16" aria-hidden="true" /> Invite</BaseButton>
      </div>
    </form>
  </div>
</template>

<style scoped>
.members {
  display: grid;
  gap: var(--space-4);
}
.list {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.member {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.member__text {
  flex: 1;
  display: grid;
  min-width: 0;
}
.member__role {
  padding: 2px 10px;
  border-radius: var(--radius-pill);
  background: var(--color-surface-2);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
.invite {
  display: grid;
  gap: var(--space-2);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-primary-soft);
}
.invite h3 {
  font-size: var(--text-lg);
}
.invite__row {
  display: flex;
  gap: var(--space-2);
}
.invite__input {
  flex: 1;
  min-width: 0;
  padding: 0.65rem 1rem;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
}
</style>
