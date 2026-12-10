<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { LogOut } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import { NAV_ITEMS } from '@/navigation'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const mobilePrimary = NAV_ITEMS.filter((item) => item.primaryOnMobile)
const mobileSecondary = NAV_ITEMS.filter((item) => !item.primaryOnMobile)
const initial = computed(() => auth.user?.displayName.trim().charAt(0).toUpperCase() ?? '')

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
  <div class="shell">
    <!-- Desktop sidebar -->
    <aside class="sidebar">
      <RouterLink :to="{ name: 'discover' }" class="brand">wander<em>list</em></RouterLink>

      <nav aria-label="Main" class="sidebar__nav">
        <RouterLink v-for="item in NAV_ITEMS" :key="item.name" :to="{ name: item.name }" class="nav-link">
          <component :is="item.icon" :size="20" :stroke-width="1.75" aria-hidden="true" />
          {{ item.label }}
        </RouterLink>
      </nav>

      <div class="sidebar__account">
        <template v-if="auth.user">
          <RouterLink :to="{ name: 'profile' }" class="account">
            <span class="avatar" aria-hidden="true">{{ initial }}</span>
            <span class="account__text">
              <span class="account__name">{{ auth.user.displayName }}</span>
              <span class="account__handle">@{{ auth.user.handle }}</span>
            </span>
          </RouterLink>
          <button class="icon-button" type="button" :disabled="signingOut" @click="signOut">
            <LogOut :size="18" aria-hidden="true" />
            <span class="visually-hidden">Sign out</span>
          </button>
        </template>
        <div v-else class="sidebar__guest">
          <BaseButton :to="{ name: 'register' }" block>Create account</BaseButton>
          <BaseButton :to="{ name: 'login' }" variant="ghost" block>Sign in</BaseButton>
        </div>
      </div>
    </aside>

    <!-- Mobile top bar -->
    <header class="topbar">
      <RouterLink :to="{ name: 'discover' }" class="brand">wander<em>list</em></RouterLink>
      <nav aria-label="More" class="topbar__nav">
        <template v-for="item in mobileSecondary" :key="item.name">
          <RouterLink v-if="item.name !== 'profile' || auth.user" :to="{ name: item.name }" class="topbar__link">
            <component :is="item.icon" :size="22" :stroke-width="1.75" aria-hidden="true" />
            <span class="visually-hidden">{{ item.label }}</span>
          </RouterLink>
        </template>
        <BaseButton v-if="!auth.user" :to="{ name: 'login' }" size="sm" variant="secondary">Sign in</BaseButton>
      </nav>
    </header>

    <main class="content">
      <div class="content__inner">
        <p v-if="auth.status === 'offline'" class="offline" role="status">
          Can't reach Wanderlist right now. Some things won't load until the connection is back.
        </p>
        <slot />
      </div>
    </main>

    <!-- Mobile bottom bar -->
    <nav aria-label="Main" class="tabbar">
      <RouterLink v-for="item in mobilePrimary" :key="item.name" :to="{ name: item.name }" class="tabbar__link">
        <component :is="item.icon" :size="22" :stroke-width="1.75" aria-hidden="true" />
        <span>{{ item.label }}</span>
      </RouterLink>
    </nav>
  </div>
</template>

<style scoped>
.shell {
  min-height: 100vh;
}

.brand {
  font-weight: var(--weight-bold);
  font-size: 1.35rem;
  letter-spacing: -0.04em;
}
.brand em {
  font-family: var(--font-display);
  font-weight: var(--weight-medium);
  color: var(--color-accent);
}

.content__inner {
  max-width: var(--content-max);
  margin: 0 auto;
}
.content {
  padding: var(--space-5) var(--space-4) calc(var(--mobile-bar-height) + var(--space-6));
}

.offline {
  margin-bottom: var(--space-5);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  background: #f6ecd6;
  color: #6f4f12;
  font-size: var(--text-sm);
}

/* ---- Mobile (default) ---- */
.sidebar {
  display: none;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-3) var(--space-4);
  background: rgb(244 241 235 / 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--color-line);
}
.topbar__nav {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.topbar__link {
  color: var(--color-ink-muted);
  padding: var(--space-1);
}
.topbar__link.router-link-active {
  color: var(--color-accent);
}

.tabbar {
  position: fixed;
  inset: auto 0 0 0;
  z-index: 10;
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  height: calc(var(--mobile-bar-height) + env(safe-area-inset-bottom));
  padding-bottom: env(safe-area-inset-bottom);
  background: var(--color-surface);
  border-top: 1px solid var(--color-line);
}
.tabbar__link {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 2px;
  font-size: 0.68rem;
  color: var(--color-ink-subtle);
}
.tabbar__link.router-link-exact-active,
.tabbar__link.router-link-active:not([href='/']) {
  color: var(--color-accent);
}

/* ---- Desktop ---- */
@media (min-width: 900px) {
  .topbar,
  .tabbar {
    display: none;
  }

  .sidebar {
    position: fixed;
    inset: 0 auto 0 0;
    width: var(--sidebar-width);
    display: flex;
    flex-direction: column;
    gap: var(--space-6);
    padding: var(--space-6) var(--space-4);
    border-right: 1px solid var(--color-line);
    background: var(--color-bg);
  }
  .sidebar .brand {
    padding: 0 var(--space-3);
  }
  .sidebar__nav {
    display: grid;
    gap: 2px;
  }
  .nav-link {
    display: flex;
    align-items: center;
    gap: var(--space-3);
    padding: 0.6rem var(--space-3);
    border-radius: var(--radius-sm);
    color: var(--color-ink-muted);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    transition:
      background var(--duration) var(--ease),
      color var(--duration) var(--ease);
  }
  .nav-link:hover {
    background: var(--color-surface-sunken);
    color: var(--color-ink);
  }
  .nav-link.router-link-exact-active,
  .nav-link.router-link-active:not([href='/']) {
    background: var(--color-surface);
    color: var(--color-ink);
    box-shadow: var(--shadow-sm);
  }
  .nav-link.router-link-exact-active svg,
  .nav-link.router-link-active:not([href='/']) svg {
    color: var(--color-accent);
  }

  .sidebar__account {
    margin-top: auto;
    display: flex;
    align-items: center;
    gap: var(--space-2);
  }
  .sidebar__guest {
    display: grid;
    gap: var(--space-2);
    width: 100%;
  }
  .account {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    gap: var(--space-3);
    padding: var(--space-2);
    border-radius: var(--radius-sm);
  }
  .account:hover {
    background: var(--color-surface-sunken);
  }
  .avatar {
    display: grid;
    place-items: center;
    flex: none;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    background: var(--color-sage);
    color: var(--color-on-accent);
    font-weight: var(--weight-bold);
  }
  .account__text {
    display: grid;
    min-width: 0;
  }
  .account__name,
  .account__handle {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .account__name {
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
  }
  .account__handle {
    font-size: var(--text-xs);
    color: var(--color-ink-subtle);
  }
  .icon-button {
    display: grid;
    place-items: center;
    width: 36px;
    height: 36px;
    border: 0;
    border-radius: 50%;
    background: transparent;
    color: var(--color-ink-muted);
    cursor: pointer;
  }
  .icon-button:hover {
    background: var(--color-surface-sunken);
    color: var(--color-ink);
  }

  .content {
    margin-left: var(--sidebar-width);
    padding: var(--space-7) var(--space-7) var(--space-8);
  }
}
</style>
