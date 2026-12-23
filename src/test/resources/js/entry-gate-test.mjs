import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const scriptPath = path.resolve('src/main/resources/static/js/script.js');
const scriptSource = fs.readFileSync(scriptPath, 'utf8');

function createClassList(initial = []) {
  const set = new Set(initial);
  return {
    add: (...names) => names.forEach((n) => set.add(n)),
    remove: (...names) => names.forEach((n) => set.delete(n)),
    contains: (name) => set.has(name),
    toggle: (name, force) => {
      if (force === undefined) {
        if (set.has(name)) {
          set.delete(name);
          return false;
        }
        set.add(name);
        return true;
      }
      if (force) set.add(name);
      else set.delete(name);
      return Boolean(force);
    }
  };
}

function createElementStub({
  id = '',
  tagName = 'DIV',
  attrs = {},
  textContent = '',
  hidden = false,
  complete = false,
  naturalWidth = 0,
  rectHeight = 0
} = {}) {
  const listeners = new Map();
  const attributes = new Map(Object.entries(attrs));
  const el = {
    id,
    tagName,
    hidden,
    complete,
    naturalWidth,
    decoded: false,
    disabled: false,
    removed: false,
    textContent,
    focused: false,
    open: false,
    classList: createClassList(),
    style: { cssText: '', minHeight: '' },
    getBoundingClientRect: () => ({ height: rectHeight }),
    decode: () => {
      el.decoded = true;
      return Promise.resolve();
    },
    getAttribute: (name) => (attributes.has(name) ? attributes.get(name) : null),
    setAttribute: (name, val) => {
      attributes.set(name, String(val));
      if (name === 'open') el.open = true;
    },
    hasAttribute: (name) => attributes.has(name),
    removeAttribute: (name) => {
      attributes.delete(name);
      if (name === 'open') el.open = false;
    },
    addEventListener: (type, handler, options) => {
      if (!listeners.has(type)) listeners.set(type, []);
      listeners.get(type).push({ handler, once: Boolean(options && options.once) });
    },
    dispatchEvent: (event) => {
      const entries = (listeners.get(event.type) || []).slice();
      for (const entry of entries) {
        if (entry.once) {
          const list = listeners.get(event.type);
          const idx = list.indexOf(entry);
          if (idx >= 0) list.splice(idx, 1);
        }
        entry.handler.call(el, event);
      }
      return !event.defaultPrevented;
    },
    focus: () => {
      el.focused = true;
    },
    showModal: () => {
      el.open = true;
      el.setAttribute('open', '');
    },
    close: () => {
      el.open = false;
      el.removeAttribute('open');
    },
    getAnimations: () => [],
    querySelector: () => null,
    querySelectorAll: () => [],
    appendChild: () => {},
    remove: () => {
      el.removed = true;
    }
  };
  return el;
}

function createStorage(initial = {}, { failGet = false, failSet = false } = {}) {
  const map = new Map(Object.entries(initial));
  return {
    getItem: (key) => {
      if (failGet) throw new Error('Storage get disabled');
      return map.has(key) ? map.get(key) : null;
    },
    setItem: (key, val) => {
      if (failSet) throw new Error('Storage set disabled');
      map.set(key, String(val));
    },
    removeItem: (key) => map.delete(key)
  };
}

function createEvent(type, { cancelable = true } = {}) {
  return {
    type,
    cancelable,
    defaultPrevented: false,
    preventDefault() {
      if (this.cancelable) this.defaultPrevented = true;
    }
  };
}

function createDomScenario({
  search = '',
  initialStorage = {},
  failGet = false,
  failSet = false,
  hasGateDialog = true,
  hasAdminDialog = true,
  supportsOverlay = false,
  deniedImageComplete = true,
  deniedImageNaturalWidth = 415,
  contentRectHeight = 167.4
} = {}) {
  const storage = createStorage(initialStorage, { failGet, failSet });
  const docListeners = new Map();
  const docClassList = createClassList(['entry-gate-pending']);
  const elements = new Map();

  const artworkStageEl = createElementStub({
    id: 'entry-gate-artwork-stage',
    tagName: 'DIV'
  });
  const defaultArtworkEl = createElementStub({
    id: 'entry-gate-artwork',
    tagName: 'IMG',
    attrs: { src: '/assets/baphomet-gate.webp', width: '415', height: '553' },
    complete: true,
    naturalWidth: 415
  });
  const deniedArtworkEl = createElementStub({
    id: 'entry-gate-artwork-denied',
    tagName: 'IMG',
    attrs: { src: '/assets/baphomet-gate-denied.webp', width: '415', height: '553' },
    complete: deniedImageComplete,
    naturalWidth: deniedImageNaturalWidth
  });
  const contentEl = createElementStub({
    id: 'entry-gate-content',
    tagName: 'DIV',
    rectHeight: contentRectHeight
  });
  const questionEl = createElementStub({
    id: 'entry-gate-question',
    tagName: 'H1',
    attrs: { 'data-i18n': 'entry_gate_question' },
    textContent: 'Antes de continuarmos, você é cristão, judeu ou muçulmano?'
  });
  const actionsEl = createElementStub({ id: 'entry-gate-actions', tagName: 'DIV' });
  const yesBtn = createElementStub({
    id: 'entry-gate-yes-btn',
    tagName: 'BUTTON',
    attrs: { 'data-i18n': 'entry_gate_yes' },
    textContent: 'SIM'
  });
  const noBtn = createElementStub({
    id: 'entry-gate-no-btn',
    tagName: 'BUTTON',
    attrs: { 'data-i18n': 'entry_gate_no' },
    textContent: 'NÃO'
  });
  const deniedEl = createElementStub({
    id: 'entry-gate-denied',
    tagName: 'P',
    attrs: { role: 'alert', tabindex: '-1', 'data-i18n': 'entry_gate_denied' },
    textContent: 'Lamento, mas este conteúdo não foi feito para você!',
    hidden: true
  });
  const gateDialog = createElementStub({
    id: 'entry-gate-dialog',
    tagName: 'DIALOG',
    attrs: { closedby: 'none', 'aria-labelledby': 'entry-gate-question' }
  });
  const adminDialog = createElementStub({
    id: 'admin-login-dialog',
    tagName: 'DIALOG',
    attrs: { closedby: 'any' }
  });

  if (hasGateDialog) {
    elements.set('entry-gate-dialog', gateDialog);
    elements.set('entry-gate-artwork-stage', artworkStageEl);
    elements.set('entry-gate-artwork', defaultArtworkEl);
    elements.set('entry-gate-artwork-denied', deniedArtworkEl);
    elements.set('entry-gate-content', contentEl);
    elements.set('entry-gate-question', questionEl);
    elements.set('entry-gate-actions', actionsEl);
    elements.set('entry-gate-yes-btn', yesBtn);
    elements.set('entry-gate-no-btn', noBtn);
    elements.set('entry-gate-denied', deniedEl);
  }
  if (hasAdminDialog) {
    elements.set('admin-login-dialog', adminDialog);
  }

  const i18nElements = hasGateDialog ? [questionEl, yesBtn, noBtn, deniedEl] : [];
  const noop = () => {};

  const documentStub = {
    readyState: 'loading',
    visibilityState: 'visible',
    hidden: false,
    documentElement: { lang: 'pt', classList: docClassList },
    body: {
      classList: createClassList(),
      appendChild: noop
    },
    createElement: () => createElementStub(),
    addEventListener: (type, handler) => {
      if (!docListeners.has(type)) docListeners.set(type, []);
      docListeners.get(type).push(handler);
    },
    getElementById: (id) => elements.get(id) || null,
    querySelector: () => null,
    querySelectorAll: (selector) => {
      if (selector === '[data-i18n]') return i18nElements;
      return [];
    }
  };

  let replacedUrl = null;
  const windowStub = {
    localStorage: storage,
    location: {
      pathname: '/',
      search,
      hash: '',
      href: `http://localhost/${search}`
    },
    history: {
      replaceState: (_state, _title, nextUrl) => {
        replacedUrl = nextUrl;
        const qIdx = String(nextUrl).indexOf('?');
        windowStub.location.search = qIdx >= 0 ? String(nextUrl).slice(qIdx) : '';
      }
    },
    CSS: {
      supports: (prop, val) => supportsOverlay && prop === 'overlay' && val === 'auto'
    },
    addEventListener: noop,
    matchMedia: () => ({ matches: false }),
    getComputedStyle: () => ({ display: 'none' }),
    setTimeout,
    clearTimeout
  };

  const context = vm.createContext({
    window: windowStub,
    document: documentStub,
    localStorage: storage,
    URLSearchParams,
    HTMLDialogElement: function HTMLDialogElement() {},
    getComputedStyle: windowStub.getComputedStyle,
    setTimeout,
    clearTimeout,
    Promise,
    console
  });
  context.HTMLDialogElement.prototype = { closedBy: '' };

  vm.runInContext(scriptSource, context, { filename: 'script.js' });

  const domReadyHandlers = docListeners.get('DOMContentLoaded') || [];
  domReadyHandlers.forEach((fn) => fn());

  return {
    api: windowStub.ArmamentoBelico,
    storage,
    docClassList,
    gateDialog,
    adminDialog,
    artworkStageEl,
    defaultArtworkEl,
    deniedArtworkEl,
    contentEl,
    questionEl,
    actionsEl,
    yesBtn,
    noBtn,
    deniedEl,
    getReplacedUrl: () => replacedUrl
  };
}

// 1. Helpers puros
const base = createDomScenario();
assert.ok(base.api && base.api._entryGateHelpers, 'ArmamentoBelico._entryGateHelpers must be exported');
const g = base.api._entryGateHelpers;

assert.equal(g.ENTRY_GATE_STORAGE_KEY, 'ab_entry_gate_passed');
assert.equal(g.hasAdminLoginBypass('?login=required'), true);
assert.equal(g.hasAdminLoginBypass('?loginError=true'), true);
assert.equal(g.hasAdminLoginBypass('?foo=bar'), false);
assert.equal(g.hasAdminLoginBypass(''), false);

assert.equal(g.shouldShowEntryGate({ isPassed: false, search: '' }), true);
assert.equal(g.shouldShowEntryGate({ isPassed: true, search: '' }), false);
assert.equal(g.shouldShowEntryGate({ isPassed: false, search: '?login=required' }), false);
assert.equal(g.shouldShowEntryGate({ isPassed: false, search: '?loginError=true' }), false);

const failingStorage = createStorage({}, { failGet: true, failSet: true });
assert.equal(g.readEntryGatePassed(failingStorage), false);
assert.doesNotThrow(() => g.markEntryGatePassed(failingStorage));

const okStorage = createStorage();
assert.equal(g.readEntryGatePassed(okStorage), false);
g.markEntryGatePassed(okStorage);
assert.equal(g.readEntryGatePassed(okStorage), true);

// 2. Primeiro acesso: abre dialog modal, remove entry-gate-pending e bloqueia Esc/cancel
assert.equal(base.gateDialog.open, true, 'entry gate should open on first visit');
assert.equal(base.docClassList.contains('entry-gate-pending'), false, 'entry-gate-pending must be removed after opening');
assert.equal(base.artworkStageEl.getAttribute('data-state'), null, 'default artwork should be active initially');
assert.equal(base.deniedArtworkEl.decoded, true, 'denied artwork should be pre-decoded once gate opens');

const cancelEvent = createEvent('cancel');
base.gateDialog.dispatchEvent(cancelEvent);
assert.equal(cancelEvent.defaultPrevented, true, 'Esc/cancel must be prevented on entry gate');
assert.equal(base.gateDialog.open, true, 'entry gate must stay open after cancel attempt');

// 3. Clique em SIM: mantém modal aberto, troca desenho para braços cruzados sem deslocar altura, oculta pergunta/botões, exibe mensagem e NÃO grava localStorage
base.yesBtn.dispatchEvent(createEvent('click'));
assert.equal(base.gateDialog.open, true);
assert.equal(base.artworkStageEl.getAttribute('data-state'), 'denied', 'YES must activate denied artwork');
assert.equal(base.artworkStageEl.getAttribute('data-denied-ready'), 'true', 'YES must mark denied artwork ready when already loaded');
assert.equal(base.contentEl.style.minHeight, '168px', 'YES must preserve content height to prevent vertical artwork shift');
assert.equal(base.questionEl.hidden, true);
assert.equal(base.actionsEl.hidden, true);
assert.equal(base.actionsEl.removed, true, 'YES must remove actions container from DOM until reload');
assert.equal(base.yesBtn.disabled, true, 'YES must disable yes button');
assert.equal(base.noBtn.disabled, true, 'YES must disable no button');
assert.equal(base.deniedEl.hidden, false);
assert.equal(base.deniedEl.focused, true);
assert.equal(base.gateDialog.getAttribute('aria-labelledby'), 'entry-gate-denied');
assert.equal(base.storage.getItem('ab_entry_gate_passed'), null, 'YES must not persist approval');

// 3a. Clique em SIM em rede lenta (imagem ainda carregando): mantém imagem base por baixo até concluir load, e degrada bem em caso de erro
const slowYes = createDomScenario({ deniedImageComplete: false, deniedImageNaturalWidth: 0 });
slowYes.yesBtn.dispatchEvent(createEvent('click'));
assert.equal(slowYes.artworkStageEl.getAttribute('data-state'), 'denied');
assert.equal(slowYes.artworkStageEl.getAttribute('data-denied-ready'), null, 'must keep default artwork visible underneath while denied image loads');
slowYes.deniedArtworkEl.complete = true;
slowYes.deniedArtworkEl.naturalWidth = 415;
slowYes.deniedArtworkEl.dispatchEvent(createEvent('load'));
assert.equal(slowYes.artworkStageEl.getAttribute('data-denied-ready'), 'true', 'must mark denied artwork ready upon load');

const errorYes = createDomScenario({ deniedImageComplete: false, deniedImageNaturalWidth: 0 });
errorYes.deniedArtworkEl.dispatchEvent(createEvent('error'));
assert.equal(errorYes.deniedArtworkEl.hidden, true, 'broken denied artwork must stay hidden so default artwork remains visible');
errorYes.yesBtn.dispatchEvent(createEvent('click'));
assert.equal(errorYes.artworkStageEl.getAttribute('data-denied-ready'), null);

// 3b. Recarregar a página após clicar em SIM: desenho inicial, pergunta e botões reaparecem normalmente
const reloadedAfterYes = createDomScenario({
  initialStorage: base.storage.getItem('ab_entry_gate_passed')
    ? { ab_entry_gate_passed: base.storage.getItem('ab_entry_gate_passed') }
    : {}
});
assert.equal(reloadedAfterYes.gateDialog.open, true, 'reloading after YES must show entry gate again');
assert.equal(reloadedAfterYes.artworkStageEl.getAttribute('data-state'), null, 'reloading after YES must restore default pointing artwork');
assert.equal(reloadedAfterYes.questionEl.hidden, false);
assert.equal(reloadedAfterYes.actionsEl.hidden, false);
assert.equal(reloadedAfterYes.actionsEl.removed, false);
assert.equal(reloadedAfterYes.yesBtn.disabled, false);
assert.equal(reloadedAfterYes.noBtn.disabled, false);
assert.equal(reloadedAfterYes.deniedEl.hidden, true);

// 4. Clique em NÃO: grava localStorage, desabilita botões, não troca desenho e fecha modal
const noFlow = createDomScenario();
assert.equal(noFlow.gateDialog.open, true);
noFlow.noBtn.dispatchEvent(createEvent('click'));
await new Promise((r) => setTimeout(r, 10));
assert.equal(noFlow.artworkStageEl.getAttribute('data-state'), null, 'NO must not switch to denied artwork');
assert.equal(noFlow.storage.getItem('ab_entry_gate_passed'), 'true', 'NO must persist approval');
assert.equal(noFlow.yesBtn.disabled, true);
assert.equal(noFlow.noBtn.disabled, true);
assert.equal(noFlow.gateDialog.open, false, 'NO must close the entry gate dialog');

// 5. Visitante recorrente (localStorage = 'true'): não abre e remove anti-flash
const returning = createDomScenario({ initialStorage: { ab_entry_gate_passed: 'true' } });
assert.equal(returning.gateDialog.open, false);
assert.equal(returning.docClassList.contains('entry-gate-pending'), false);

// 6. Bypass ?login=required e ?loginError=true mesmo após initAdminLoginModal limpar a query string
const loginRequired = createDomScenario({ search: '?login=required' });
assert.equal(loginRequired.adminDialog.open, true, 'admin login dialog should open');
assert.equal(loginRequired.gateDialog.open, false, 'entry gate must stay closed on ?login=required');
assert.equal(loginRequired.docClassList.contains('entry-gate-pending'), false);
assert.equal(loginRequired.getReplacedUrl(), '/');

const loginError = createDomScenario({ search: '?loginError=true' });
assert.equal(loginError.adminDialog.open, true);
assert.equal(loginError.gateDialog.open, false, 'entry gate must stay closed on ?loginError=true');

// 7. Admin autenticado (sem #entry-gate-dialog no DOM): limpa entry-gate-pending sem erro
const adminSession = createDomScenario({ hasGateDialog: false, hasAdminDialog: false });
assert.equal(adminSession.docClassList.contains('entry-gate-pending'), false);

// 8. Resiliência quando localStorage lança erro: ainda abre o gate
const blockedStorage = createDomScenario({ failGet: true, failSet: true });
assert.equal(blockedStorage.gateDialog.open, true);
blockedStorage.noBtn.dispatchEvent(createEvent('click'));
await new Promise((r) => setTimeout(r, 10));
assert.equal(blockedStorage.gateDialog.open, false);

// 9. Suporte i18n PT e EN
const ptFlow = createDomScenario({ initialStorage: { ab_lang: 'pt' } });
assert.equal(ptFlow.questionEl.textContent, 'Antes de continuarmos, você é cristão, judeu ou muçulmano?');
assert.equal(ptFlow.yesBtn.textContent, 'SIM');
assert.equal(ptFlow.noBtn.textContent, 'NÃO');
assert.equal(ptFlow.deniedEl.textContent, 'Lamento, mas este conteúdo não foi feito para você!');

const enFlow = createDomScenario({ initialStorage: { ab_lang: 'en' } });
assert.equal(enFlow.questionEl.textContent, 'Before we continue, are you Christian, Jewish, or Muslim?');
assert.equal(enFlow.yesBtn.textContent, 'YES');
assert.equal(enFlow.noBtn.textContent, 'NO');
assert.equal(enFlow.deniedEl.textContent, 'Sorry, but this content was not made for you!');

console.log('entry-gate-test.mjs: ALL PASSED');
