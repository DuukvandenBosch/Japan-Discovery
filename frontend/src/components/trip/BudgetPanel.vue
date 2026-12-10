<script setup lang="ts">
import { computed, ref } from 'vue'
import { Pencil, Plus, Trash2, Wallet } from 'lucide-vue-next'
import { tripsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { Expense, ExpenseCategory, TripDetail } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextField from '@/components/ui/TextField.vue'
import { useToast } from '@/composables/useToast'
import { EXPENSE_LABELS, formatDate, formatMoney } from '@/lib/format'

const props = defineProps<{ detail: TripDetail }>()
const emit = defineEmits<{ update: [detail: TripDetail] }>()
const toast = useToast()

const COLORS: Record<ExpenseCategory, string> = {
  ACCOMMODATION: 'var(--cat-1)',
  TRANSPORT: 'var(--cat-2)',
  FOOD: 'var(--cat-3)',
  ACTIVITIES: 'var(--cat-5)',
  SHOPPING: 'var(--cat-4)',
  OTHER: 'var(--cat-0)'
}

const currency = computed(() => props.detail.trip.currency)
const budget = computed(() => props.detail.budget)
const scale = computed(() =>
  Math.max(budget.value.budget ?? 0, budget.value.estimatedTotal, budget.value.actualTotal, 1)
)
const spentShare = computed(() => Math.min(100, (budget.value.actualTotal / scale.value) * 100))
const plannedShare = computed(() => Math.min(100, (budget.value.estimatedTotal / scale.value) * 100))

// ---- expense dialog
const open = ref(false)
const editing = ref<Expense | null>(null)
const description = ref('')
const category = ref<ExpenseCategory>('ACCOMMODATION')
const estimated = ref('')
const actual = ref('')
const spentOn = ref('')
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)
const categoryOptions = (Object.keys(EXPENSE_LABELS) as ExpenseCategory[]).map((c) => ({
  value: c,
  label: EXPENSE_LABELS[c]
}))

function edit(expense: Expense | null) {
  editing.value = expense
  description.value = expense?.description ?? ''
  category.value = expense?.category ?? 'ACCOMMODATION'
  estimated.value = expense?.estimatedAmount != null ? String(expense.estimatedAmount) : ''
  actual.value = expense?.actualAmount != null ? String(expense.actualAmount) : ''
  spentOn.value = expense?.spentOn ?? ''
  error.value = ''
  fieldErrors.value = {}
  open.value = true
}

function amount(value: unknown): number | null {
  const raw = String(value ?? '').trim()
  return raw === '' ? null : Number(raw)
}

async function submit() {
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  const input = {
    description: description.value.trim(),
    category: category.value,
    estimatedAmount: amount(estimated.value),
    actualAmount: amount(actual.value),
    spentOn: spentOn.value || null
  }
  try {
    const id = props.detail.trip.id
    emit(
      'update',
      editing.value ? await tripsApi.updateExpense(id, editing.value.id, input) : await tripsApi.addExpense(id, input)
    )
    open.value = false
  } catch (e) {
    const apiError = toApiError(e)
    fieldErrors.value = apiError.fieldErrors
    error.value = Object.keys(apiError.fieldErrors).length ? '' : apiError.message
  } finally {
    saving.value = false
  }
}

async function remove(expense: Expense) {
  if (!window.confirm(`Delete “${expense.description}”?`)) return
  try {
    emit('update', await tripsApi.removeExpense(props.detail.trip.id, expense.id))
  } catch (e) {
    toast.error(e)
  }
}
</script>

<template>
  <div class="budget">
    <section class="summary">
      <div class="summary__numbers">
        <div>
          <span class="summary__label">Budget</span>
          <strong>{{ budget.budget != null ? formatMoney(budget.budget, currency) : 'Not set' }}</strong>
        </div>
        <div>
          <span class="summary__label">Planned</span>
          <strong>{{ formatMoney(budget.estimatedTotal, currency) }}</strong>
        </div>
        <div>
          <span class="summary__label">Spent</span>
          <strong>{{ formatMoney(budget.actualTotal, currency) }}</strong>
        </div>
        <div v-if="budget.remaining != null">
          <span class="summary__label">Left</span>
          <strong :class="{ summary__over: budget.remaining < 0 }">{{
            formatMoney(budget.remaining, currency)
          }}</strong>
        </div>
      </div>
      <div class="meter" aria-hidden="true">
        <span class="meter__planned" :style="{ width: `${plannedShare}%` }" />
        <span class="meter__spent" :style="{ width: `${spentShare}%` }" />
      </div>
      <ul v-if="budget.byCategory.length" class="legend">
        <li v-for="c in budget.byCategory" :key="c.category" :style="{ '--c': COLORS[c.category] }">
          {{ EXPENSE_LABELS[c.category] }}
          <strong>{{ formatMoney(c.actual || c.estimated, currency) }}</strong>
        </li>
      </ul>
    </section>

    <div class="section-title">
      <h3>Expenses</h3>
      <BaseButton size="sm" @click="edit(null)"><Plus :size="15" aria-hidden="true" /> Add expense</BaseButton>
    </div>
    <ul v-if="detail.expenses.length" class="expenses">
      <li
        v-for="expense in detail.expenses"
        :key="expense.id"
        class="expense"
        :style="{ '--c': COLORS[expense.category] }"
      >
        <span class="expense__dot" aria-hidden="true" />
        <span class="expense__text">
          <strong>{{ expense.description }}</strong>
          <span class="subtle">
            {{ EXPENSE_LABELS[expense.category]
            }}<template v-if="expense.spentOn"> · {{ formatDate(expense.spentOn) }}</template>
            <template v-if="detail.members.length > 1 && expense.addedBy"> · {{ expense.addedBy }}</template>
          </span>
        </span>
        <span class="expense__amounts">
          <span v-if="expense.actualAmount != null">{{ formatMoney(expense.actualAmount, currency) }}</span>
          <span v-if="expense.estimatedAmount != null" class="subtle"
            >est. {{ formatMoney(expense.estimatedAmount, currency) }}</span
          >
        </span>
        <BaseButton variant="ghost" size="sm" icon @click="edit(expense)">
          <Pencil :size="15" aria-hidden="true" /><span class="visually-hidden">Edit</span>
        </BaseButton>
        <BaseButton variant="ghost" size="sm" icon @click="remove(expense)">
          <Trash2 :size="15" aria-hidden="true" /><span class="visually-hidden">Delete</span>
        </BaseButton>
      </li>
    </ul>
    <EmptyState
      v-else
      compact
      :icon="Wallet"
      title="No expenses yet"
      description="Add what you expect to spend (hotels, rail passes, tickets) and fill in the real amounts as you go."
    />

    <ModalDialog
      v-model:open="open"
      :title="editing ? 'Edit expense' : 'Add expense'"
      :description="`Amounts in ${currency}.`"
    >
      <form id="expense-form" class="form" @submit.prevent="submit">
        <FormAlert v-if="error" :message="error" />
        <TextField
          v-model="description"
          label="What for?"
          placeholder="Hotel in Kyoto"
          :maxlength="200"
          :error="fieldErrors.description"
          required
        />
        <SelectField v-model="category" label="Category" :options="categoryOptions" />
        <div class="form__row">
          <TextField
            v-model="estimated"
            label="Estimated"
            type="number"
            min="0"
            step="0.01"
            :error="fieldErrors.estimatedAmount"
          />
          <TextField
            v-model="actual"
            label="Actually spent"
            type="number"
            min="0"
            step="0.01"
            :error="fieldErrors.actualAmount"
          />
        </div>
        <TextField v-model="spentOn" label="Date (optional)" type="date" :error="fieldErrors.spentOn" />
      </form>
      <template #footer>
        <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
        <BaseButton type="submit" form="expense-form" :loading="saving">Save</BaseButton>
      </template>
    </ModalDialog>
  </div>
</template>

<style scoped>
.budget {
  display: grid;
  gap: var(--space-5);
}
.summary {
  display: grid;
  gap: var(--space-4);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-night);
  color: #fff;
}
.summary__numbers {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: var(--space-4);
}
.summary__numbers div {
  display: grid;
}
.summary__label {
  color: rgb(255 255 255 / 0.6);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.08em;
}
.summary__numbers strong {
  font-family: var(--font-display);
  font-size: var(--text-xl);
}
.summary__over {
  color: #fca5a5;
}
.meter {
  position: relative;
  height: 12px;
  border-radius: var(--radius-pill);
  background: rgb(255 255 255 / 0.12);
  overflow: hidden;
}
.meter span {
  position: absolute;
  inset: 0 auto 0 0;
  border-radius: inherit;
}
.meter__planned {
  background: rgb(94 234 212 / 0.45);
}
.meter__spent {
  background: var(--color-sun);
}
.legend {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: var(--text-sm);
}
.legend li {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.legend li::before {
  content: '';
  width: 10px;
  height: 10px;
  border-radius: 3px;
  background: var(--c);
}
.expenses {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.expense {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.expense__dot {
  flex: none;
  width: 12px;
  height: 12px;
  border-radius: 4px;
  background: var(--c);
}
.expense__text {
  flex: 1;
  display: grid;
  min-width: 0;
}
.expense__amounts {
  display: grid;
  justify-items: end;
  font-weight: var(--weight-bold);
}
.form {
  display: grid;
  gap: var(--space-4);
}
.form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-3);
}
</style>
