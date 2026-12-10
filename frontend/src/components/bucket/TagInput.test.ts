import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import TagInput from './TagInput.vue'

function mountTags(initial: string[] = []) {
  const wrapper = mount(TagInput, {
    props: {
      modelValue: initial,
      'onUpdate:modelValue': (value: string[]) => wrapper.setProps({ modelValue: value })
    }
  })
  return wrapper
}

describe('TagInput', () => {
  it('adds tags on Enter and comma, trimming # and skipping duplicates', async () => {
    const wrapper = mountTags(['food'])
    const input = wrapper.find('input')

    await input.setValue('#ramen')
    await input.trigger('keydown', { key: 'Enter' })
    await input.setValue('Food, night out')
    await input.trigger('keydown', { key: ',' })

    expect(wrapper.props('modelValue')).toEqual(['food', 'ramen', 'night out'])
  })

  it('removes the last tag with Backspace on an empty input', async () => {
    const wrapper = mountTags(['a', 'b'])
    await wrapper.find('input').trigger('keydown', { key: 'Backspace' })
    expect(wrapper.props('modelValue')).toEqual(['a'])
  })
})
