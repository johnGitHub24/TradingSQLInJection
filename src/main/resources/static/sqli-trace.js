/**
 * 【職責】OWASP Lab hover 呼叫鏈純函式（對齊 TradingProtection privacy-trace.js）。
 * 【技巧】不碰 DOM；Node／瀏覽器共用；對照表只從 /code-trace.json 來。
 * 【概念】畫面 data-trace → traces[key]；entries／methods 提供入口與每格中文說明。
 */
export const ACTION_TRACE_KEYS = [
  'action:sqli-vuln', 'action:sqli-secure',
  'action:xss-vuln', 'action:xss-secure',
  'action:csrf-vuln', 'action:csrf-secure',
  'action:idor-vuln', 'action:idor-secure',
  'action:scope-vuln', 'action:scope-secure',
  'action:auth-vuln', 'action:auth-secure',
  'action:bac-vuln', 'action:bac-secure',
  'action:ssrf-vuln', 'action:ssrf-secure',
  'action:path-vuln', 'action:path-secure',
  'action:cmd-vuln', 'action:cmd-secure',
  'action:sde-vuln', 'action:sde-secure'
];

export function expectedTraceKeys() {
  return [...ACTION_TRACE_KEYS];
}

/** 【職責】依類別簡名判斷分層。 */
export function layerOf(simpleName) {
  if (simpleName.endsWith('Controller')) return 'Controller';
  if (simpleName.endsWith('Interceptor')) return 'Interceptor';
  if (simpleName.endsWith('Service')) return 'Service';
  if (simpleName.endsWith('Repository')) return 'Repository';
  return 'Domain';
}

export function formatRef(ref) {
  const [fqcn, method] = String(ref).split('#');
  const simple = fqcn.slice(fqcn.lastIndexOf('.') + 1);
  return { ref, label: simple + '.' + method, layer: layerOf(simple) };
}

const ENTRY_ZH = { HTTP: 'HTTP', KAFKA: 'Kafka', SCHEDULED: '排程', NONE: '無程式路徑' };

/** 與 Java CodeTraceFixtures.entryKey 同規則。 */
export function entryKey(e) {
  if (!e || !e.kind) return null;
  const detail = { HTTP: e.method + ' ' + e.path, KAFKA: e.topic, SCHEDULED: e.property ?? e.every }[e.kind];
  return detail ? e.kind + ' ' + detail : null;
}

/**
 * 【職責】依 key 組出 tooltip 模型；查無 key 回 null。
 * @returns {{key, kind, kindZh, entry, entryZh, zh, steps}|null}
 */
export function buildTrace(traces, key, glossary = {}) {
  const t = key && traces ? traces[key] : null;
  if (!t) return null;
  const e = t.entry || { kind: 'NONE' };
  let entry = '目前沒有程式路徑會產生此狀態';
  if (e.kind === 'HTTP') entry = e.method + ' ' + e.path;
  else if (e.kind === 'KAFKA') entry = 'topic ' + e.topic;
  else if (e.kind === 'SCHEDULED') entry = '@Scheduled（${' + (e.every || e.property) + '}）';
  const methods = glossary.methods || {};
  return {
    key,
    kind: e.kind,
    kindZh: ENTRY_ZH[e.kind] ?? e.kind,
    entry,
    entryZh: (glossary.entries || {})[entryKey(e)] || '',
    zh: t.zh ?? '',
    steps: (t.chain || []).map((ref) => ({ ...formatRef(ref), zh: methods[ref] || '' }))
  };
}
