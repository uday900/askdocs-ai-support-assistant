(function () {
  'use strict';

  var script = document.currentScript;
  if (!script || window.__askdocsLoaded) return;
  window.__askdocsLoaded = true;

  var key = script.getAttribute('data-key');
  if (!key) { console.error('[AskDocs] Missing data-key attribute'); return; }

  var CHAT_URL = new URL(script.src).origin + '/api/v1/chat/send-message';
  var STORE_KEY = 'askdocs_session_' + key;
  var TIMEOUT_MS = 30000;

  function storeGet() { try { return sessionStorage.getItem(STORE_KEY); } catch (e) { return null; } }
  function storeSet(v) { try { sessionStorage.setItem(STORE_KEY, v); } catch (e) { /* private mode */ } }

  var sessionId = storeGet();
  var busy = false;
  var lastQuestion = null;

  // ---------- DOM ----------
  var host = document.createElement('div');
  host.id = 'askdocs-widget';
  var root = host.attachShadow({ mode: 'open' });

  var style = document.createElement('style');
  style.textContent = [
    ':host{all:initial}',
    '*{box-sizing:border-box;font-family:system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}',
    '.fab{position:fixed;right:20px;bottom:20px;width:56px;height:56px;border-radius:50%;border:0;background:#0F5F57;color:#fff;cursor:pointer;box-shadow:0 4px 14px rgba(0,0,0,.25);display:flex;align-items:center;justify-content:center;z-index:2147483646}',
    '.fab svg{width:26px;height:26px;fill:#fff}',
    '.panel{position:fixed;right:20px;bottom:88px;width:min(380px,calc(100vw - 32px));height:min(560px,calc(100vh - 120px));background:#fff;border-radius:14px;box-shadow:0 8px 30px rgba(0,0,0,.25);display:none;flex-direction:column;overflow:hidden;z-index:2147483647;color:#1a1a1a}',
    '.panel.open{display:flex}',
    '.head{background:#0F5F57;color:#fff;padding:14px 16px;font-weight:600;font-size:15px;display:flex;justify-content:space-between;align-items:center}',
    '.close{background:none;border:0;color:#fff;font-size:22px;line-height:1;cursor:pointer}',
    '.msgs{flex:1;overflow-y:auto;padding:14px;display:flex;flex-direction:column;gap:10px;background:#f6f8f8}',
    '.row{display:flex;flex-direction:column;max-width:85%}',
    '.row.user{align-self:flex-end;align-items:flex-end}',
    '.row.bot{align-self:flex-start;align-items:flex-start}',
    '.bubble{padding:9px 12px;border-radius:12px;font-size:14px;line-height:1.45;overflow-wrap:anywhere}',
    '.user .bubble{background:#0F5F57;color:#fff;border-bottom-right-radius:4px;white-space:pre-wrap}',
    '.bubble>*+*{margin-top:8px}',
    '.bubble p{margin:0}',
    '.bubble ul,.bubble ol{margin:0;padding-left:20px}',
    '.bubble li+li{margin-top:3px}',
    '.bubble strong{font-weight:600}',
    '.bot .bubble a{color:#0F5F57;text-decoration:underline}',
    '.bot .bubble{background:#fff;border:1px solid #e3e8e8;border-bottom-left-radius:4px}',
    '.bot.error .bubble{border-color:#e6b8b8;background:#fdf3f3}',
    '.chips{display:flex;flex-wrap:wrap;gap:6px;margin-top:6px}',
    '.chip{font-size:11px;padding:3px 8px;border-radius:999px;background:#e3f1ef;color:#0F5F57}',
    '.chip.none{background:#eceeee;color:#666}',
    '.retry{margin-top:6px;font-size:12px;background:none;border:1px solid #0F5F57;color:#0F5F57;border-radius:6px;padding:3px 10px;cursor:pointer}',
    '.dots{display:flex;gap:4px;padding:4px 2px}',
    '.dots i{width:7px;height:7px;border-radius:50%;background:#9aa7a7;animation:b 1.2s infinite ease-in-out}',
    '.dots i:nth-child(2){animation-delay:.15s}.dots i:nth-child(3){animation-delay:.3s}',
    '@keyframes b{0%,80%,100%{opacity:.3;transform:scale(.8)}40%{opacity:1;transform:scale(1)}}',
    'form{display:flex;gap:8px;padding:10px;border-top:1px solid #e3e8e8;background:#fff}',
    'input{flex:1;min-width:0;border:1px solid #cfd8d8;border-radius:8px;padding:9px 10px;font-size:16px;outline:none}',
    'input:focus{border-color:#0F5F57}',
    '.send{background:#0F5F57;color:#fff;border:0;border-radius:8px;padding:0 14px;cursor:pointer;font-size:14px}',
    '.send:disabled{opacity:.5;cursor:not-allowed}'
  ].join('');
  root.appendChild(style);

  function el(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text != null) n.textContent = text;        // never innerHTML
    return n;
  }

  var fab = el('button', 'fab');
  fab.setAttribute('aria-label', 'Open chat');
  fab.innerHTML = '<svg viewBox="0 0 24 24"><path d="M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-5 4v-4H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"/></svg>'; // static markup only

  var panel = el('div', 'panel');
  panel.setAttribute('role', 'dialog');
  panel.setAttribute('aria-label', 'Chat assistant');

  var head = el('div', 'head');
  head.appendChild(el('span', null, 'Ask us anything'));
  var closeBtn = el('button', 'close', '\u00d7');
  closeBtn.setAttribute('aria-label', 'Close chat');
  head.appendChild(closeBtn);

  var msgs = el('div', 'msgs');
  msgs.setAttribute('aria-live', 'polite');

  var form = el('form');
  var input = el('input');
  input.type = 'text';
  input.maxLength = 500;
  input.placeholder = 'Type your question...';
  input.setAttribute('aria-label', 'Your question');
  var sendBtn = el('button', 'send', 'Send');
  sendBtn.type = 'submit';
  form.appendChild(input);
  form.appendChild(sendBtn);

  panel.appendChild(head);
  panel.appendChild(msgs);
  panel.appendChild(form);
  root.appendChild(panel);
  root.appendChild(fab);

  // ---------- safe markdown subset ----------
  // Supports paragraphs, line breaks, **bold**, "- " and "1. " lists, and http(s) links.
  // Everything is built with createElement/textContent, never innerHTML.
  var INLINE_RE = /\*\*([^*]+?)\*\*|(!?)\[([^\]]+?)\]\((\S+?)\)|(https?:\/\/[^\s<>()]+)/g;

  function safeHref(u) {
    try {
      var parsed = new URL(u);
      return (parsed.protocol === 'http:' || parsed.protocol === 'https:') ? parsed.href : null;
    } catch (e) { return null; }
  }

  function appendLink(parent, label, url) {
    var href = safeHref(url);
    if (!href) { parent.appendChild(document.createTextNode(label)); return; }   // javascript:, data:, relative...
    var a = document.createElement('a');
    a.href = href;
    a.target = '_blank';
    a.rel = 'noopener noreferrer';
    a.textContent = label;
    parent.appendChild(a);
  }

  function renderInline(text, parent) {
    var last = 0, m;
    INLINE_RE.lastIndex = 0;
    while ((m = INLINE_RE.exec(text)) !== null) {
      if (m.index > last) parent.appendChild(document.createTextNode(text.slice(last, m.index)));
      if (m[1] !== undefined) {
        var b = document.createElement('strong');
        b.textContent = m[1];
        parent.appendChild(b);
      } else if (m[3] !== undefined) {
        if (m[2]) parent.appendChild(document.createTextNode(m[3]));   // image: show alt text only, never load it
        else appendLink(parent, m[3], m[4]);
      } else {
        var url = m[5], trail = '';
        var t = url.match(/[.,;:!?]+$/);
        if (t) { trail = t[0]; url = url.slice(0, url.length - trail.length); }
        appendLink(parent, url, url);
        if (trail) parent.appendChild(document.createTextNode(trail));
      }
      last = INLINE_RE.lastIndex;
    }
    if (last < text.length) parent.appendChild(document.createTextNode(text.slice(last)));
  }

  function renderMarkdown(text, container) {
    var lines = String(text).replace(/\r\n?/g, '\n').split('\n');
    var p = null, list = null, listTag = null;

    lines.forEach(function (raw) {
      var line = raw.replace(/\s+$/, '');
      if (!line.trim()) { p = null; list = null; listTag = null; return; }

      var bullet = line.match(/^\s*[-*\u2022]\s+(.*)$/);
      var number = line.match(/^\s*\d+[.)]\s+(.*)$/);
      if (bullet || number) {
        var tag = bullet ? 'ul' : 'ol';
        if (!list || listTag !== tag) {
          list = document.createElement(tag);
          listTag = tag;
          container.appendChild(list);
        }
        p = null;
        var li = document.createElement('li');
        renderInline((bullet || number)[1], li);
        list.appendChild(li);
        return;
      }

      list = null; listTag = null;
      var heading = line.match(/^\s{0,3}#{1,6}\s+(.*)$/);   // headings are not supported: show as bold text
      if (heading) {
        p = null;
        var hp = document.createElement('p');
        var strong = document.createElement('strong');
        renderInline(heading[1], strong);
        hp.appendChild(strong);
        container.appendChild(hp);
        return;
      }

      if (!p) { p = document.createElement('p'); container.appendChild(p); }
      else { p.appendChild(document.createElement('br')); }
      renderInline(line.trim(), p);
    });
  }

  // ---------- rendering ----------
  function scrollDown() { msgs.scrollTop = msgs.scrollHeight; }

  function addUser(text) {
    var row = el('div', 'row user');
    row.appendChild(el('div', 'bubble', text));
    msgs.appendChild(row);
    scrollDown();
  }

  function addBot(text, sources, answered, isError) {
    var row = el('div', 'row bot' + (isError ? ' error' : ''));
    var bubble = el('div', 'bubble');
    if (isError) bubble.textContent = text; else renderMarkdown(text, bubble);
    row.appendChild(bubble);
    if (!isError) {
      var chips = el('div', 'chips');
      if (answered && sources && sources.length) {
        sources.forEach(function (s) {
          var label = s.fileName + (s.page != null ? ' \u00b7 p.' + s.page : '');
          chips.appendChild(el('span', 'chip', label));
        });
      } else if (!answered) {
        chips.appendChild(el('span', 'chip none', 'No matching source'));
      }
      if (chips.childNodes.length) row.appendChild(chips);
    }
    msgs.appendChild(row);
    scrollDown();
    return row;
  }

  function addTyping() {
    var row = el('div', 'row bot');
    var bubble = el('div', 'bubble');
    var dots = el('div', 'dots');
    dots.appendChild(el('i')); dots.appendChild(el('i')); dots.appendChild(el('i'));
    bubble.appendChild(dots);
    row.appendChild(bubble);
    msgs.appendChild(row);
    scrollDown();
    return row;
  }

  function errorText(status) {
    if (status === 401 || status === 403) return 'This assistant is not set up for this website.';
    if (status === 429) return 'Too many questions right now. Please wait a minute and try again.';
    if (status === 400) return 'Please ask a shorter question (up to 500 characters).';
    return 'Sorry, something went wrong. Please try again.';
  }

  function showError(message) {
    var row = addBot(message, null, false, true);
    var retry = el('button', 'retry', 'Retry');
    retry.type = 'button';
    retry.addEventListener('click', function () {
      row.remove();
      send(lastQuestion, true);
    });
    row.appendChild(retry);
  }

  // ---------- sending ----------
  function setBusy(v) { busy = v; sendBtn.disabled = v; input.disabled = v; if (!v) input.focus(); }

  function send(question, isRetry) {
    if (busy || !question) return;
    lastQuestion = question;
    if (!isRetry) addUser(question);
    setBusy(true);
    var typing = addTyping();

    var ctrl = new AbortController();
    var timer = setTimeout(function () { ctrl.abort(); }, TIMEOUT_MS);

    var requestBody = { question: question };
    if (sessionId) requestBody.sessionId = sessionId;

    fetch(CHAT_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Public-Key': key },
      body: JSON.stringify(requestBody),
      signal: ctrl.signal
    })
      .then(function (res) {
        if (!res.ok) { var e = new Error('http'); e.status = res.status; throw e; }
        return res.json();
      })
      .then(function (payload) {
        var data = payload && payload.data ? payload.data : payload;   // backend wraps the result in { data, success, timestamp }
        if (!data || typeof data.answer !== 'string') throw new Error('Unexpected response');
        if (data.sessionId) { sessionId = data.sessionId; storeSet(sessionId); }
        typing.remove();
        addBot(data.answer, data.sources, data.answered, false);
      })
      .catch(function (err) {
        typing.remove();
        showError(errorText(err && err.status));
      })
      .finally(function () {
        clearTimeout(timer);
        setBusy(false);
      });
  }

  // ---------- events ----------
  function toggle(open) {
    panel.classList.toggle('open', open);
    if (open) input.focus();
  }
  fab.addEventListener('click', function () { toggle(!panel.classList.contains('open')); });
  closeBtn.addEventListener('click', function () { toggle(false); });
  form.addEventListener('submit', function (e) {
    e.preventDefault();
    var q = input.value.trim();
    if (!q) return;
    input.value = '';
    send(q, false);
  });

  addBot('Hi! Ask me a question and I will look it up in our documents.', null, true, false);

  function mount() { document.body.appendChild(host); }
  if (document.body) mount(); else document.addEventListener('DOMContentLoaded', mount);
})();