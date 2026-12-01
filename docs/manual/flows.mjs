/**
 * 【職責】TradingSQLInJection 操作手冊劇本（截圖＋紅框）。
 * 【概念】EOS 機制 5；bootRun :8100 後 .\docs\run-manual.ps1 重產。
 */

export const meta = {
  title: 'TradingSQLInJection 操作手冊',
  subtitle: 'OWASP（Open Worldwide Application Security Project／開放全球應用程式安全專案）Security Demo Lab — 教學入口／案例卡／SQLI 對照（自動截圖）',
  prereq: [
    { item: '網址', value: 'http://localhost:8100/', note: 'Gradle bootRun（勿綠箭頭）' },
    { item: '文件', value: '名詞小辭典／使用介紹／案例說明', note: '首頁導航與 Demo 入口' },
    { item: '驗證', value: 'check.ps1 + Release Gate', note: '手冊不進 check' }
  ]
};

export const chapters = [
  { id: 'start', title: '開始：教學入口' },
  { id: 'docs', title: '名詞與案例說明' },
  { id: 'lab', title: 'SQL Injection 動手對照' }
];

export const outcomes = [
  { key: 'home', label: '首頁教學入口可見', step: 'overview', tone: 'ok' },
  { key: 'sqli', label: 'Vulnerable／Secure 對照完成', step: 'sqli-try', tone: 'ok' }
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
    purpose: '先找到教學文件，再動手打 API。',
    ops: ['開啟 http://localhost:8100/', '確認頂欄與 Demo 入口', '需要時點「名詞小辭典」'],
    expect: '首頁載入；nav-glossary／demo-entry 可見。',
    cases: ['DASH-DOC'],
    api: 'GET /',
    traceKey: null
  },
  {
    id: 'glossary',
    chapter: 'docs',
    title: '名詞小辭典：資安詞彙白話',
    shot: 'full',
    async run({ ui }) {
      await ui.openGlossary();
    },
    callouts: [
      { sel: 'h1', text: '名詞小辭典標題' },
      { sel: 'table', text: '名詞／白話／使用範本三欄' }
    ],
    purpose: '面試與實作前先對齊詞彙（SQLI、BOLA、SSRF…）。',
    ops: ['點首頁「名詞小辭典」', '掃過 SQL Injection／PreparedStatement／BOLA'],
    expect: '表格含 SQL Injection、CSRF、SSRF 等列。',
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
      await ui.page.waitForSelector('[data-case="SQLI"]', { visible: true, timeout: 15000 });
    },
    callouts: [
      { sel: 'h1', text: '案例說明總標題' },
      { sel: '[data-case="SQLI"]', text: 'SQLI：Vulnerable→SCAN→Analysis→Remediation→Test' },
      { sel: '[data-case="XSS"]', text: 'XSS 五階段（往下還有八案）' }
    ],
    purpose: '每個弱點都用同一套五階段敘事，方便展示 Secure SDLC。',
    ops: ['開啟案例說明', '從 SQLI 讀到 SDE', '對照 Swagger 路徑'],
    expect: '至少看到 SQLI／XSS 兩塊五階段表。',
    cases: ['SQLI-001', 'XSS-001'],
    api: 'GET /docs/案例說明.html',
    traceKey: null
  },
  {
    id: 'cards',
    chapter: 'lab',
    title: '首頁案例卡：十議題一覽',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
      await ui.page.$eval('[data-testid="case-grid"]', (el) => el.scrollIntoView({ block: 'start' }));
      await new Promise((r) => setTimeout(r, 200));
    },
    callouts: [
      { sel: '[data-testid="card-sqli"]', text: 'SQL Injection 卡（含 Case ID）' },
      { sel: '[data-testid="card-idor"]', text: 'IDOR／BOLA 卡' },
      { sel: '[data-testid="card-ssrf"]', text: 'SSRF 卡' }
    ],
    purpose: '一頁對照十個攻擊面與說明連結。',
    ops: ['捲到案例網格', '點任一「說明」進五階段'],
    expect: 'case-grid 可見多張卡片。',
    cases: ['DASH-DOC'],
    api: 'GET /',
    traceKey: null
  },
  {
    id: 'sqli-try',
    chapter: 'lab',
    title: '動手：Vulnerable 注入 vs Secure 參數化',
    shot: 'full',
    async run({ ui }) {
      await ui.open();
      await ui.page.$eval('[data-testid="sqli-try"]', (el) => el.scrollIntoView({ block: 'center' }));
      await ui.page.click('[data-testid="btn-vuln"]');
      await ui.page.waitForFunction(
        () => (document.querySelector('[data-testid="out"]')?.textContent || '').includes('"username"'),
        { timeout: 15000 }
      );
      await new Promise((r) => setTimeout(r, 300));
    },
    callouts: [
      { sel: '[data-testid="input-username"]', text: '注入字串預填' },
      { sel: '[data-testid="btn-vuln"]', text: 'Vulnerable：應回 3 筆' },
      { sel: '[data-testid="btn-secure"]', text: '再按 Secure：應回 []' },
      { sel: '[data-testid="out"]', text: '回應區：對照筆數差異' }
    ],
    purpose: '同一 payload，拼接可改語意、參數化不可。',
    ops: ['確認輸入為注入字串', '按 Vulnerable', '再按 Secure 對照'],
    expect: 'out 區顯示 JSON；Vulnerable 含多筆 username。',
    cases: ['SQLI-002', 'SQLI-003'],
    api: 'GET /api/vulnerable/users · GET /api/secure/users',
    traceKey: null
  }
];
