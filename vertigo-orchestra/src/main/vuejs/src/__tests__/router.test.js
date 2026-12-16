import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import axios from 'axios'
import router from '../router/index.js'
import VuOApp from '../views/VuOApp.vue'
import VuOHome from '../views/VuOHome.vue'
import VuOProcess from '../views/VuOProcess.vue'
import NotFound from '../views/NotFound.vue'

// The Quasar components of the views
const quasarStubs = Object.fromEntries(['q-avatar', 'q-btn', 'q-card', 'q-card-section', 'q-expansion-item', 'q-form', 'q-icon',
  'q-infinite-scroll', 'q-input', 'q-item', 'q-item-section', 'q-list', 'q-radio', 'q-separator', 'q-spinner', 'q-spinner-ios',
  'q-splitter', 'q-tab', 'q-tab-panel', 'q-tab-panels', 'q-table', 'q-tabs', 'q-td', 'q-tooltip', 'q-tr'].map(name => [name, true]))

let consoleMessages

beforeEach(() => {
  consoleMessages = []
  vi.spyOn(console, 'error').mockImplementation((...args) => consoleMessages.push(args.join(' ')))
  vi.spyOn(console, 'warn').mockImplementation((...args) => consoleMessages.push(args.join(' ')))
  // the api of orchestra : a process definition, no execution
  vi.spyOn(axios, 'get').mockImplementation(url => Promise.resolve({ data: url.includes('/definitions/') ? { label: 'My process' } : [] }))
})

afterEach(() => {
  vi.restoreAllMocks()
})

async function mountApp(path) {
  await router.push(path)
  const wrapper = mount(VuOApp, {
    props: { apiUrl: 'http://test' },
    global: {
      plugins: [router],
      mocks: { $vui: globalThis.$vui, $q: globalThis.window.Quasar },
      stubs: quasarStubs
    }
  })
  await router.isReady()
  await flushPromises()
  return wrapper
}

describe('router - navigation between the views', () => {
  it('home, then a process, then home again', async () => {
    const wrapper = await mountApp('/')
    expect(wrapper.findComponent(VuOHome).exists()).toBe(true)

    await router.push('/process/MyProcess')
    await flushPromises()
    const process = wrapper.findComponent(VuOProcess)
    expect(process.exists()).toBe(true)
    expect(process.props('processName')).toBe('MyProcess')
    expect(process.props('apiUrl')).toBe('http://test')
    expect(axios.get).toHaveBeenCalledWith('http://test/definitions/MyProcess')
    expect(wrapper.findComponent(VuOHome).exists()).toBe(false)

    await router.push('/')
    await flushPromises()
    expect(wrapper.findComponent(VuOHome).exists()).toBe(true)
    expect(wrapper.findComponent(VuOProcess).exists()).toBe(false)
    expect(consoleMessages).toEqual([])
  })

  it('unknown path : not found', async () => {
    const wrapper = await mountApp('/unknown/path')
    expect(wrapper.findComponent(NotFound).exists()).toBe(true)
    expect(wrapper.text()).toContain('404 Not found')
    expect(consoleMessages).toEqual([])
  })
})
