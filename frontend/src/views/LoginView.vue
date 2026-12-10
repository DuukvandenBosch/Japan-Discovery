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

const form = reactive({ email: '', password: '' })
const fieldErrors = ref<Record<string, string>>({})
const error = ref('')
const submitting = ref(false)

async function submit() {
  error.value = ''
  fieldErrors.value = {}
  submitting.value = true
  try {
    await auth.login({ ...form })
    await router.replace(safeRedirect(route.query.redirect))
  } catch (e) {
    const apiError = toApiError(e)
    error.value = apiError.message
    fieldErrors.value = apiError.fieldErrors
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthCard title="Welcome back" subtitle="Sign in to see your bucket list, collections and trips.">
    <form class="form" novalidate @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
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
        autocomplete="current-password"
        :error="fieldErrors.password"
        required
      />
      <BaseButton type="submit" :loading="submitting" block>Sign in</BaseButton>
    </form>
    <template #footer>
      New here? <RouterLink :to="{ name: 'register', query: route.query }">Create an account</RouterLink>
    </template>
  </AuthCard>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
</style>
