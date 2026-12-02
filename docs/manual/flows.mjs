/**
 * 【職責】TradingSQLInJection 操作手冊劇本（截圖＋紅框）。
 * 【概念】EOS 機制 5；每張議題卡＝獨立案例（參數／結果互不共用）。
 */

export const meta = {
  title: 'TradingSQLInJection 操作手冊',
  subtitle: 'OWASP Security Demo Lab — 教學入口／十議題獨立可改參數試煉（自動截圖）',
  prereq: [
    { item: '網址', value: 'http://localhost:8100/', note: 'Gradle bootRun（勿綠箭頭）' },
    { item: '文件', value: '名詞小辭典／使用介紹／案例說明', note: '首頁導航與 Demo 入口' },
    { item: '驗證', value: 'check.ps1 + Release Gate', note: '手冊不進 check' }
  ]
};

export const chapters = [
  { id: 'start', title: '開始：教學入口' },
  { id: 'docs', title: '名詞與案例說明' },
  { id: 'lab', title: '十議題獨立動手' }
];

export const outcomes = [
  { key: 'home', label: '首頁教學入口可見', step: 'overview', tone: 'ok' },
  { key: 'sqli', label: 'SQLI 卡片獨立對照完成', step: 'sqli-try', tone: 'ok' },
  { key: 'xss', label: 'XSS 卡片獨立對照完成', step: 'xss-try', tone: 'ok' }
];

export const steps = [
  {
    id: 'overview',
    chapter: 'start',
    title: '首頁：教學導航與 Demo 入口',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
    },
    callouts: [
      { sel: '[data-testid="nav-glossary"]', text: '名詞小辭典（連結列最前）' },
      { sel: '[data-testid="nav-usage"]', text: '使用介紹' },
      { sel: '[data-testid="nav-cases"]', text: '案例說明（十案五階段）' },
      { sel: '[data-testid="nav-manual"]', text: '本操作手冊' },
      { sel: '[data-eos-demo-entry="true"]', text: 'Demo 入口卡：文件／Swagger／H2' }
    ],
    purpose: '先找到教學文件，再在各議題卡獨立動手。',
    ops: ['開啟 http://localhost:8100/', '確認頂欄與 Demo 入口'],
    expect: '首頁載入；nav-glossary／demo-entry 可見。',
    cases: ['DASH-DOC'],
    api: 'GET /',
    traceKey: null
  },
  {
    id: 'glossary',
    chapter: 'docs',
    title: '名詞小辭典：資安詞彙白話（含全名）',
    shot: 'full',
    async run({ ui }) {
      await ui.openGlossary();
    },
    callouts: [
      { sel: 'h1', text: '名詞小辭典標題' },
      { sel: 'table', text: '縮寫＝全名／白話／使用範本' }
    ],
    purpose: '面試與實作前先對齊詞彙。',
    ops: ['點首頁「名詞小辭典」', '確認左欄有全名括註'],
    expect: '表格含 XSS／CSRF／SSRF 等列。',
    cases: ['DASH-DOC'],
    api: 'GET /docs/glossary.html',
    traceKey: null
  },
  {
    id: 'cases',
    chapter: 'docs',
    title: '案例說明：五階段結構',
    shot: 'full',
    async run({ ui }) {
      await ui.open('/docs/案例說明.html');
      await ui.page.waitForFunction(
        () => {
          const hs = [...document.querySelectorAll('#content h2')].map((h) => h.textContent || '');
          return hs.some((t) => t.includes('SQLI')) && hs.some((t) => t.includes('XSS'));
        },
        { timeout: 20000 }
      );
    },
    callouts: [
      { sel: 'h1', text: '案例說明總標題' },
      { sel: '#content h2', text: '各議題 H2（SQLI／XSS／…）' },
      { sel: '#content table', text: '五階段表' }
    ],
    purpose: '每個弱點同一套五階段敘事。',
    ops: ['開啟案例說明', '從 SQLI 讀到 SDE'],
    expect: '至少看到 SQLI／XSS 兩塊。',
    cases: ['SQLI-001', 'XSS-001'],
    api: 'GET /docs/案例說明.html',
    traceKey: null
  },
  {
    id: 'cards',
    chapter: 'lab',
    title: '十議題卡：每卡獨立參數＋結果',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
      await ui.page.$eval('[data-testid="case-grid"]', (el) => el.scrollIntoView({ block: 'start' }));
      await ui.page.waitForSelector('[data-lab="xss"]', { visible: true, timeout: 10000 });
      await new Promise((r) => setTimeout(r, 200));
    },
    callouts: [
      { sel: '[data-testid="trace-hint"]', text: 'hover tip 教學提示（機制 4）' },
      { sel: '[data-testid="card-sqli"]', text: 'SQLI：本卡專屬輸入／按鈕／結果' },
      { sel: '[data-testid="card-xss"]', text: 'XSS：本卡專屬輸入／按鈕／結果' },
      { sel: '[data-testid="card-ssrf"]', text: '其餘議題同理，互不共用結果區' }
    ],
    purpose: '一卡一案例；滑過 Vulnerable／Secure 看 HTTP→Controller→Service 中文 tip。',
    ops: ['捲動十議題清單', '確認每卡底下都有原文輸入與 Vulnerable／Secure', '滑過任一鈕看 tip'],
    expect: '每張 panel 內有 card-lab；鈕帶 data-trace。',
    cases: ['DASH-DOC', 'TRACE-001'],
    api: 'GET / · /code-trace.json',
    traceKey: 'action:sqli-vuln'
  },
  {
    id: 'sqli-try',
    chapter: 'lab',
    title: 'SQLI 卡：獨立注入對照',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
      await ui.page.$eval('[data-testid="card-sqli"]', (el) => el.scrollIntoView({ block: 'center' }));
      await ui.page.click('[data-testid="btn-vuln"]');
      await ui.page.waitForFunction(
        () => (document.querySelector('[data-testid="out"]')?.textContent || '').includes('"username"'),
        { timeout: 15000 }
      );
      await new Promise((r) => setTimeout(r, 300));
    },
    callouts: [
      { sel: '[data-testid="input-username"]', text: 'SQLI 專屬原文（可改）' },
      { sel: '[data-testid="btn-vuln"]', text: '本卡 Vulnerable' },
      { sel: '[data-testid="out"]', text: '本卡結果區（不影響其他議題）' }
    ],
    purpose: '只動 SQLI 卡；結果寫在本卡 pre。',
    ops: ['在 SQLI 卡改 username', '按 Vulnerable', '可再按 Secure'],
    expect: 'out 僅出現在 SQLI 卡內。',
    cases: ['SQLI-002', 'SQLI-003'],
    api: 'GET /api/vulnerable/users · /api/secure/users',
    traceKey: null
  },
  {
    id: 'xss-try',
    chapter: 'lab',
    title: 'XSS 卡：獨立原文／URL 編碼對照',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
      await ui.page.$eval('[data-testid="card-xss"]', (el) => el.scrollIntoView({ block: 'center' }));
      await ui.page.waitForSelector('[data-testid="lab-xss-vuln"]', { visible: true, timeout: 10000 });
      await ui.page.click('[data-testid="lab-xss-vuln"]');
      await ui.page.waitForFunction(
        () => {
          const t = document.querySelector('[data-testid="lab-out-xss"]')?.textContent || '';
          return t.includes('URL 編碼') && (t.includes('200') || t.includes('<html'));
        },
        { timeout: 20000 }
      );
      // 確認 SQLI 結果區未被蓋掉（仍為預設或先前狀態皆可，重點是 XSS 寫自己的 out）
      await new Promise((r) => setTimeout(r, 300));
    },
    callouts: [
      { sel: '[data-lab-field="xss.q"]', text: 'XSS 專屬 q 原文' },
      { sel: '[data-testid="lab-xss-vuln"]', text: '本卡 Vulnerable' },
      { sel: '[data-testid="lab-out-xss"]', text: '本卡結果區' }
    ],
    purpose: 'XSS 與 SQLI 結果互不干擾。',
    ops: ['捲到 XSS 卡', '可改 q', '按 Vulnerable', '看本卡結果含原文／URL 編碼'],
    expect: 'lab-out-xss 有回應；不必捲到頁尾共用區。',
    cases: ['XSS-001'],
    api: 'GET /api/vulnerable/xss',
    traceKey: null
  }
];
