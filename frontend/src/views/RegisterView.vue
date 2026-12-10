<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AuthCard from '@/components/auth/AuthCard.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import TextField from '@/components/ui/TextField.vue'
import { toApiError } from '@/api/http'
import { safeRedirect } from '@/router'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ displayName: '', handle: '', email: '', password: '' })
const fieldErrors = ref<Record<string, string>>({})
const error = ref('')
const submitting = ref(false)

async function submit() {
  error.value = ''
  fieldErrors.value = {}
  submitting.value = true
  try {
    await auth.register({ ...form })
    await router.replace(safeRedirect(route.query.redirect, '/bucket-list'))
  } catch (e) {
    const apiError = toApiError(e)
    fieldErrors.value = apiError.fieldErrors
    // Field problems are shown next to the fields; anything else goes in the banner.
    error.value = Object.keys(apiError.fieldErrors).length > 0 ? '' : apiError.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthCard title="Create your account" subtitle="Your bucket list stays private until you choose to share it.">
    <form class="form" novalidate @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <TextField
        v-model="form.displayName"
        label="Name"
        autocomplete="name"
        :error="fieldErrors.displayName"
        required
      />
      <TextField
        v-model="form.handle"
        label="Handle"
        autocomplete="username"
        hint="3–30 letters, numbers or underscores. Used in your public profile link."
        :error="fieldErrors.handle"
        required
      />
      <TextField
        v-model="form.email"
        label="Email"
        type="email"
        autocomplete="email"
        :error="fieldErrors.email"
        required
      />
      <TextField
        v-model="form.password"
        label="Password"
        type="password"
        autocomplete="new-password"
        hint="At least 8 characters."
        :error="fieldErrors.password"
        required
      />
      <BaseButton type="submit" :loading="submitting" block>Create account</BaseButton>
    </form>
    <template #footer>
      Already have an account? <RouterLink :to="{ name: 'login', query: route.query }">Sign in</RouterLink>
    </template>
  </AuthCard>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
</style>
