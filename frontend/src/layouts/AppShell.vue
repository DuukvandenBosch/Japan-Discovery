<script setup lang="ts">
import { ref } from 'vue'
import { useQueryClient } from '@tanstack/vue-query'
import { useRouter } from 'vue-router'
import { LogOut, Users } from 'lucide-vue-next'
import BrandMark from '@/components/BrandMark.vue'
import SaveDialog from '@/components/place/SaveDialog.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import ToastHost from '@/components/ui/ToastHost.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { NAV_ITEMS } from '@/navigation'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const client = useQueryClient()

const mobilePrimary = NAV_ITEMS.filter((item) => item.primaryOnMobile)

const signingOut = ref(false)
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
  <div class="shell">
    <a href="#main" class="skip-link">Skip to content</a>
    <header class="topbar">
      <div class="topbar__inner">
        <BrandMark />

        <nav aria-label="Main" class="topnav">
          <RouterLink v-for="item in NAV_ITEMS" :key="item.name" :to="{ name: item.name }" class="topnav__link">
            <component :is="item.icon" :size="18" :stroke-width="2.25" aria-hidden="true" />
            {{ item.label }}
          </RouterLink>
        </nav>

        <div class="topbar__account">
          <RouterLink :to="{ name: 'community' }" class="topbar__icon mobile-only">
            <Users :size="22" aria-hidden="true" />
            <span class="visually-hidden">Community</span>
          </RouterLink>
          <template v-if="auth.user">
            <RouterLink :to="{ name: 'profile' }" class="account">
              <UserAvatar :name="auth.user.displayName" :size="34" />
              <span class="account__name desktop-only">{{ auth.user.displayName }}</span>
              <span class="visually-hidden">Your profile</span>
            </RouterLink>
            <button class="topbar__icon desktop-only" type="button" :disabled="signingOut" @click="signOut">
              <LogOut :size="18" aria-hidden="true" />
              <span class="visually-hidden">Sign out</span>
            </button>
          </template>
          <template v-else>
            <BaseButton :to="{ name: 'login' }" variant="ghost" size="sm">Sign in</BaseButton>
            <BaseButton :to="{ name: 'register' }" size="sm" class="desktop-only">Join free</BaseButton>
          </template>
        </div>
      </div>
    </header>

    <main id="main" class="content">
      <p v-if="auth.status === 'offline'" class="offline" role="status">
        Can't reach Wanderlist right now. Some things won't load until the connection is back.
      </p>
      <slot />
    </main>

    <nav aria-label="Main" class="tabbar">
      <RouterLink v-for="item in mobilePrimary" :key="item.name" :to="{ name: item.name }" class="tabbar__link">
        <span class="tabbar__icon"
          ><component :is="item.icon" :size="21" :stroke-width="2.25" aria-hidden="true"
        /></span>
        <span>{{ item.label }}</span>
      </RouterLink>
    </nav>

    <SaveDialog />
    <ToastHost />
  </div>
</template>

<style scoped>
.shell {
  min-height: 100vh;
}
.skip-link {
  position: absolute;
  left: -9999px;
  top: 8px;
  z-index: 100;
  padding: 8px 14px;
  border-radius: var(--radius-pill);
  background: var(--color-night);
  color: #fff;
}
.skip-link:focus {
  left: 8px;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgb(244 246 250 / 0.85);
  backdrop-filter: saturate(1.6) blur(14px);
  border-bottom: 1px solid var(--color-line);
}
.topbar__inner {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  max-width: calc(var(--content-max) + 2 * var(--space-6));
  height: var(--topbar-height);
  margin: 0 auto;
  padding: 0 var(--space-4);
}
.topnav {
  display: none;
}
.topbar__account {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-left: auto;
}
.topbar__icon {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: var(--color-ink-muted);
  cursor: pointer;
}
.topbar__icon:hover,
.topbar__icon.router-link-active {
  background: var(--color-surface-2);
  color: var(--color-ink);
}
.account {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 3px;
  border-radius: var(--radius-pill);
}
.account:hover,
.account.router-link-active {
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.account__name {
  max-width: 140px;
  padding-right: var(--space-3);
  overflow: hidden;
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content {
  max-width: calc(var(--content-max) + 2 * var(--space-6));
  margin: 0 auto;
  padding: var(--space-5) var(--space-4) calc(var(--tabbar-height) + var(--space-7));
}
.offline {
  margin-bottom: var(--space-5);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  background: var(--color-sun-soft);
  color: #7a4d00;
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}

.tabbar {
  position: fixed;
  inset: auto 10px calc(10px + env(safe-area-inset-bottom)) 10px;
  z-index: 20;
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  height: var(--tabbar-height);
  padding: 6px;
  border-radius: var(--radius-lg);
  background: var(--color-night);
  box-shadow: var(--shadow-lg);
}
.tabbar__link {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 2px;
  border-radius: var(--radius-md);
  color: rgb(255 255 255 / 0.6);
  font-size: 0.66rem;
  font-weight: var(--weight-bold);
}
.tabbar__link.router-link-exact-active,
.tabbar__link.router-link-active:not([href='/']) {
  color: var(--color-sun);
  background: rgb(255 255 255 / 0.08);
}

.desktop-only {
  display: none;
}

@media (min-width: 1000px) {
  .mobile-only,
  .tabbar {
    display: none;
  }
  .desktop-only {
    display: inline-flex;
  }
  .topbar__inner {
    padding: 0 var(--space-6);
  }
  .topnav {
    display: flex;
    gap: 2px;
    margin-left: var(--space-5);
    padding: 4px;
    border-radius: var(--radius-pill);
    background: var(--color-surface);
    box-shadow: var(--shadow-sm);
  }
  .topnav__link {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 0.5rem 0.95rem;
    border-radius: var(--radius-pill);
    color: var(--color-ink-muted);
    font-size: var(--text-sm);
    font-weight: var(--weight-bold);
    transition:
      background var(--duration) var(--ease),
      color var(--duration) var(--ease);
  }
  .topnav__link:hover {
    color: var(--color-ink);
    background: var(--color-surface-2);
  }
  .topnav__link.router-link-exact-active,
  .topnav__link.router-link-active:not([href='/']) {
    background: var(--color-night);
    color: #fff;
  }
  .topnav__link.router-link-exact-active svg,
  .topnav__link.router-link-active:not([href='/']) svg {
    color: var(--color-sun);
  }
  .content {
    padding: var(--space-6) var(--space-6) var(--space-8);
  }
}
</style>
