<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const signingOut = ref(false)
async function signOut() {
  signingOut.value = true
  try {
    await auth.logout()
  } finally {
    signingOut.value = false
    await router.push({ name: 'discover' })
  }
}
</script>

<template>
  <div v-if="auth.user">
    <PageHeader :title="auth.user.displayName" :eyebrow="`@${auth.user.handle}`">
      <template #actions>
        <BaseButton variant="secondary" :loading="signingOut" @click="signOut">Sign out</BaseButton>
      </template>
    </PageHeader>

    <section class="card" aria-labelledby="account-title">
      <h2 id="account-title" class="card__title">Account</h2>
      <dl class="details">
        <div>
          <dt>Name</dt>
          <dd>{{ auth.user.displayName }}</dd>
        </div>
        <div>
          <dt>Handle</dt>
          <dd>@{{ auth.user.handle }}</dd>
        </div>
        <div>
          <dt>Email</dt>
          <dd>{{ auth.user.email }} <span class="private">Only visible to you</span></dd>
        </div>
      </dl>
    </section>
  </div>
</template>

<style scoped>
.card {
  display: grid;
  gap: var(--space-4);
  max-width: 640px;
  padding: var(--space-5);
  background: var(--color-surface);
  border: 1px solid var(--color-line);
  border-radius: var(--radius-md);
}
.card__title {
  font-size: var(--text-lg);
}
.details {
  display: grid;
  gap: var(--space-3);
  margin: 0;
}
.details div {
  display: grid;
  grid-template-columns: 110px 1fr;
  gap: var(--space-3);
}
.details dt {
  color: var(--color-ink-subtle);
  font-size: var(--text-sm);
}
.details dd {
  margin: 0;
  overflow-wrap: anywhere;
}
.private {
  margin-left: var(--space-2);
  font-size: var(--text-xs);
  color: var(--color-ink-subtle);
}
</style>
