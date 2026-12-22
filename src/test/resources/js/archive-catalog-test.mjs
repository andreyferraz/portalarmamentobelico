import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const scriptPath = path.resolve('src/main/resources/static/js/script.js');
const scriptSource = fs.readFileSync(scriptPath, 'utf8');

function createStorage() {
  const map = new Map();
  return {
    getItem: (key) => (map.has(key) ? map.get(key) : null),
    setItem: (key, val) => map.set(key, String(val)),
    removeItem: (key) => map.delete(key)
  };
}

function loadScriptSandbox() {
  const storage = createStorage();
  const noop = () => {};
  const documentStub = {
    readyState: 'loading',
    visibilityState: 'visible',
    hidden: false,
    documentElement: { lang: 'pt' },
    body: { classList: { contains: () => false, add: noop, remove: noop } },
    addEventListener: noop,
    getElementById: () => null,
    querySelector: () => null,
    querySelectorAll: () => []
  };
  const windowStub = {
    localStorage: storage,
    location: { pathname: '/arquivo', search: '', hash: '', href: 'http://localhost/arquivo' },
    history: { replaceState: noop },
    addEventListener: noop,
    matchMedia: () => ({ matches: false })
  };
  const context = vm.createContext({
    window: windowStub,
    document: documentStub,
    localStorage: storage,
    URLSearchParams,
    console
  });
  vm.runInContext(scriptSource, context, { filename: 'script.js' });
  return windowStub.ArmamentoBelico;
}

const api = loadScriptSandbox();
assert.ok(api && api._archiveHelpers, 'ArmamentoBelico._archiveHelpers must be exported');

const h = api._archiveHelpers;

// 1. parseMagazineYear & formatMagazineYearLabel
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseMagazineYear('Ano 1'))),
  { key: '1', num: 1, raw: 'Ano 1' }
);
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseMagazineYear('Ano 01'))),
  { key: '1', num: 1, raw: 'Ano 01' }
);
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseMagazineYear('Year 09'))),
  { key: '9', num: 9, raw: 'Year 09' }
);
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseMagazineYear('Especial'))),
  { key: 'raw:especial', num: null, raw: 'Especial' }
);
assert.equal(h.parseMagazineYear('   '), null);
assert.equal(h.parseMagazineYear(null), null);

assert.equal(h.formatMagazineYearLabel({ key: '1', num: 1, raw: 'Ano 1' }, 'pt'), 'Ano 01');
assert.equal(h.formatMagazineYearLabel({ key: '1', num: 1, raw: 'Ano 01' }, 'en'), 'Year 01');
assert.equal(h.formatMagazineYearLabel({ key: '18', num: 18, raw: 'Ano 18' }, 'pt'), 'Ano 18');
assert.equal(h.formatMagazineYearLabel({ key: 'raw:especial', num: null, raw: 'Especial' }, 'pt'), 'Especial');

// 2. buildMagazineYearOptions: deduplicação e ordenação numérica decrescente (sem bug lexicográfico)
const sampleItems = [
  { id: '1', inStock: true, magazineYear: 'Ano 1' },
  { id: '2', inStock: false, magazineYear: 'Ano 01' },
  { id: '3', inStock: false, magazineYear: 'Ano 10' },
  { id: '4', inStock: true, magazineYear: 'Ano 2' },
  { id: '5', inStock: false, magazineYear: 'Ano 18' },
  { id: '6', inStock: false, magazineYear: 'Year 18' },
  { id: '7', inStock: false, magazineYear: 'Edição Especial' },
  { id: '8', inStock: true, magazineYear: 'Bônus' }
];
const optionsPt = h.buildMagazineYearOptions(sampleItems, 'pt');
assert.deepEqual(
  JSON.parse(JSON.stringify(optionsPt.map((o) => ({ value: o.value, label: o.label })))),
  [
    { value: '18', label: 'Ano 18' },
    { value: '10', label: 'Ano 10' },
    { value: '2', label: 'Ano 02' },
    { value: '1', label: 'Ano 01' },
    { value: 'raw:bônus', label: 'Bônus' },
    { value: 'raw:edição especial', label: 'Edição Especial' }
  ]
);
const optionsEn = h.buildMagazineYearOptions(sampleItems, 'en');
assert.equal(optionsEn[0].label, 'Year 18');
assert.equal(optionsEn[3].label, 'Year 01');

// 3. filterArchiveItems: combinação lógica AND (estoque + ano)
assert.equal(h.filterArchiveItems(sampleItems, 'all', 'all').length, 8);
assert.equal(h.filterArchiveItems(sampleItems, 'instock', 'all').length, 3);
assert.equal(h.filterArchiveItems(sampleItems, 'soldout', 'all').length, 5);
assert.deepEqual(
  Array.from(h.filterArchiveItems(sampleItems, 'soldout', '1').map((i) => i.id)),
  ['2']
);
assert.deepEqual(
  Array.from(h.filterArchiveItems(sampleItems, 'instock', '18')),
  []
);

// 4. paginateArchiveItems: 12 por página + clamping + página única
const twentyFive = Array.from({ length: 25 }, (_, i) => ({ id: String(i + 1) }));
const p1 = h.paginateArchiveItems(twentyFive, 1, 12);
assert.equal(p1.totalItems, 25);
assert.equal(p1.totalPages, 3);
assert.equal(p1.currentPage, 1);
assert.equal(p1.items.length, 12);
assert.equal(p1.startIndex, 1);
assert.equal(p1.endIndex, 12);

const p3 = h.paginateArchiveItems(twentyFive, 99, 12);
assert.equal(p3.currentPage, 3);
assert.equal(p3.items.length, 1);
assert.equal(p3.startIndex, 25);
assert.equal(p3.endIndex, 25);

const pNeg = h.paginateArchiveItems(twentyFive, -5, 12);
assert.equal(pNeg.currentPage, 1);

const emptyPage = h.paginateArchiveItems([], 2, 12);
assert.equal(emptyPage.totalItems, 0);
assert.equal(emptyPage.totalPages, 1);
assert.equal(emptyPage.currentPage, 1);
assert.equal(emptyPage.items.length, 0);
assert.equal(emptyPage.startIndex, 0);
assert.equal(emptyPage.endIndex, 0);

// 5. buildPaginationPages: reticências para muitas páginas
assert.deepEqual(Array.from(h.buildPaginationPages(1, 1)), [1]);
assert.deepEqual(Array.from(h.buildPaginationPages(4, 7)), [1, 2, 3, 4, 5, 6, 7]);
assert.deepEqual(Array.from(h.buildPaginationPages(1, 10)), [1, 2, 3, 4, 'ellipsis', 10]);
assert.deepEqual(Array.from(h.buildPaginationPages(3, 10)), [1, 2, 3, 4, 'ellipsis', 10]);
assert.deepEqual(Array.from(h.buildPaginationPages(5, 10)), [1, 'ellipsis', 4, 5, 6, 'ellipsis', 10]);
assert.deepEqual(Array.from(h.buildPaginationPages(8, 10)), [1, 'ellipsis', 7, 8, 9, 10]);
assert.deepEqual(Array.from(h.buildPaginationPages(10, 10)), [1, 'ellipsis', 7, 8, 9, 10]);

// 6. parseArchiveQueryParams & buildArchiveQueryString (validação estrita)
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseArchiveQueryParams('?estoque=soldout&ano=18&pagina=2'))),
  { stock: 'soldout', year: '18', page: 2 }
);
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseArchiveQueryParams('?estoque=hacker&ano=&pagina=-3'))),
  { stock: 'all', year: 'all', page: 1 }
);
assert.deepEqual(
  JSON.parse(JSON.stringify(h.parseArchiveQueryParams('?pagina=abc'))),
  { stock: 'all', year: 'all', page: 1 }
);
assert.equal(
  h.buildArchiveQueryString('?ref=home&estoque=soldout', { stock: 'all', year: 'all', page: 1 }),
  '?ref=home'
);
assert.equal(
  h.buildArchiveQueryString('?ref=home', { stock: 'instock', year: '18', page: 3 }),
  '?ref=home&estoque=instock&ano=18&pagina=3'
);
assert.equal(
  h.buildArchiveQueryString('', { stock: 'all', year: 'all', page: 1 }),
  ''
);

// 7. Constante de paginação
assert.equal(h.ITEMS_PER_PAGE, 12);

console.log('archive-catalog-test.mjs: ALL PASSED');
