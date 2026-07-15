const state = { status: null, selectedTaskRunId: null, taskPoll: null, comparisonPoll: null };
const titles = { dashboard: 'Обзор проекта', search: 'Поиск', indexing: 'Индексация', sources: 'Источники документов', documents: 'Документы', plugins: 'Плагины', comparison: 'Сравнение алгоритмов', tasks: 'Тесты и рабочие задачи' };

const $ = selector => document.querySelector(selector);
const $$ = selector => [...document.querySelectorAll(selector)];

async function api(url, options = {}) {
    const response = await fetch(url, options);
    const text = await response.text();
    let data;
    try { data = text ? JSON.parse(text) : {}; } catch { data = { error: text || `HTTP ${response.status}` }; }
    if (!response.ok) {
        const error = new Error(data.error || `HTTP ${response.status}`);
        error.status = response.status;
        error.data = data;
        throw error;
    }
    return data;
}

function notify(message, error = false) {
    const node = $('#notification');
    node.textContent = message;
    node.classList.toggle('error', error);
    node.classList.remove('hidden');
    clearTimeout(notify.timer);
    notify.timer = setTimeout(() => node.classList.add('hidden'), 4500);
}

function formData(form) { return new FormData(form); }

function navigate(page) {
    $$('.nav-item').forEach(item => item.classList.toggle('active', item.dataset.page === page));
    $$('.page').forEach(item => item.classList.toggle('active', item.id === `page-${page}`));
    $('#page-title').textContent = titles[page];
    if (page === 'sources') loadSources();
    if (page === 'documents') loadDocuments();
    if (page === 'plugins') loadPlugins();
    if (page === 'comparison') loadComparison();
    if (page === 'tasks') loadTasks();
    if (page !== 'comparison') scheduleComparisonPolling(false);
}

async function loadStatus() {
    const data = await api('/api/status');
    state.status = data;
    $('#metric-documents').textContent = data.documentCount.toLocaleString('ru-RU');
    $('#metric-plugins').textContent = data.pluginCount;
    $('#metric-index').textContent = data.bindings['index.algorithm.id'] || '—';
    $('#metric-ranking').textContent = data.bindings['ranking.algorithm.id'] || '—';
    $('#storage-location').textContent = data.settings['storage.path'] || '—';
    $('#server-address').textContent = data.baseUrl.replace(/^https?:\/\//, '');
    $('#bindings-list').innerHTML = Object.entries(data.bindings).sort().map(([key, value]) => `<div class="key-value"><span>${escapeHtml(key)}</span><code>${escapeHtml(value)}</code></div>`).join('');
    document.body.classList.toggle('tasks-disabled', !data.developmentTasksEnabled);
}

async function loadPlugins() {
    const plugins = await api('/api/plugins');
    $('#plugins-table').innerHTML = plugins.map(plugin => `<tr><td><strong>${escapeHtml(plugin.id)}</strong><br><span class="muted">${escapeHtml(plugin.mainClass)}</span></td><td>${escapeHtml(plugin.version)}</td><td>${plugin.components.map(c => `<code>${escapeHtml(shortName(c.contract))} / ${escapeHtml(c.id)}</code>`).join('')}</td><td>${plugin.requires.length ? plugin.requires.map(escapeHtml).join('<br>') : '<span class="muted">—</span>'}</td></tr>`).join('');
}

async function loadDocuments() {
    const data = await api('/api/documents?limit=500');
    $('#documents-list').innerHTML = data.documents.length
        ? data.documents.map(documentListItemHtml).join('')
        : '<div class="empty-state">Документов пока нет.</div>';
}

function documentListItemHtml(document) {
    const title = document.title || document.id;
    const safeUri = safeExternalUrl(document.uri);
    const titleHtml = safeUri
        ? `<a class="document-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
        : `<span class="document-title">${escapeHtml(title)}</span>`;
    const uriHtml = document.uri
        ? `<div class="document-uri">${escapeHtml(document.uri)}</div>`
        : '';
    const length = Number(document.textLength || 0).toLocaleString('ru-RU');

    return `<article class="document-item">
        <div class="document-item-header">
            <div>${titleHtml}${uriHtml}</div>
            <span class="document-length">${length} chars</span>
        </div>
        <div class="document-preview">${escapeHtml(document.textPreview || '')}</div>
        <div class="document-id">${escapeHtml(document.id)}</div>
    </article>`;
}


function sourceReportHtml(report) {
    if (!report) {
        return '<div class="source-report empty-source-report">Синхронизация ещё не запускалась.</div>';
    }

    const values = [
        ['Просканировано', report.scannedCount],
        ['Проиндексировано', report.indexedCount],
        ['Пропущено', report.skippedCount],
        ['Ошибки', report.failedCount],
        ['Batch-ей', report.batchCount],
        ['Analysis', `${Number(report.analysisMillis).toFixed(3)} ms`],
        ['Merge', `${Number(report.mergeMillis).toFixed(3)} ms`],
        ['Save', `${Number(report.saveMillis).toFixed(3)} ms`],
        ['Total', `${Number(report.totalMillis).toFixed(3)} ms`]
    ];
    const errors = report.errors?.length
        ? `<div class="source-errors">${report.errors.map(error => `<div><strong>${escapeHtml(error.itemReference || 'source')}</strong><span>${escapeHtml(error.message)}</span></div>`).join('')}</div>`
        : '';

    return `<div class="source-report">
        <div class="source-report-heading">
            <strong>Последний отчёт</strong>
            <span class="source-state ${report.successful ? 'success' : 'warning'}">${report.successful ? 'SUCCESS' : 'PARTIAL'}</span>
        </div>
        <div class="source-report-grid">${values.map(([label, value]) => `<div class="report-value"><span>${label}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${errors}
    </div>`;
}

function sourceCardHtml(source) {
    const properties = Object.entries(source.properties || {});
    const propertiesHtml = properties.length
        ? properties.map(([key, value]) => `<div class="source-property"><span>${escapeHtml(key)}</span><code>${escapeHtml(value)}</code></div>`).join('')
        : '<span class="muted">Параметры отсутствуют.</span>';

    return `<article class="source-card" data-source-id="${escapeHtml(source.sourceId)}">
        <div class="source-card-heading">
            <div>
                <span class="source-type">${escapeHtml(source.typeId)}</span>
                <h3>${escapeHtml(source.sourceId)}</h3>
            </div>
            <form class="source-sync-form">
                <label>Потоки<input name="parallelism" type="number" min="1" max="256" value="4"></label>
                <button class="button primary" type="submit">Синхронизировать</button>
            </form>
        </div>
        <div class="source-properties">${propertiesHtml}</div>
        <div class="source-report-slot">${sourceReportHtml(source.lastReport)}</div>
    </article>`;
}

async function loadSources() {
    const sources = await api('/api/sources');
    $('#sources-list').innerHTML = sources.length
        ? sources.map(sourceCardHtml).join('')
        : '<div class="empty-state">Источники не настроены. Добавьте document.sources в конфигурацию приложения.</div>';

    $$('.source-sync-form').forEach(form => form.addEventListener('submit', async event => {
        event.preventDefault();
        const card = form.closest('.source-card');
        const sourceId = card.dataset.sourceId;
        const button = form.querySelector('button');
        const originalText = button.textContent;
        button.disabled = true;
        button.textContent = 'Синхронизация…';

        try {
            const report = await api(`/api/sources/${encodeURIComponent(sourceId)}/sync`, {
                method: 'POST',
                body: formData(form)
            });
            card.querySelector('.source-report-slot').innerHTML = sourceReportHtml(report);
            notify(`Источник ${sourceId}: проиндексировано ${report.indexedCount}, ошибок ${report.failedCount}.`, !report.successful);
            await loadStatus();
        } catch (error) {
            if (error.data?.report) {
                card.querySelector('.source-report-slot').innerHTML = sourceReportHtml(error.data.report);
            }
            notify(error.message, true);
        } finally {
            button.disabled = false;
            button.textContent = originalText;
        }
    }));
}

function renderSearch(data, ranked) {
    $('#search-results-title').textContent = ranked ? 'BM25 top-k' : `${data.mode} поиск`;
    $('#search-meta').textContent = `${data.hitCount} результатов · ${data.terms.join(', ') || 'нет терминов'}`;
    const hits = data.hits;
    $('#search-results').innerHTML = hits.length ? hits.map((hit, index) => {
        const document = ranked ? hit.document : hit;
        const title = document.title || document.id;
        const safeUri = safeExternalUrl(document.uri);
        const titleHtml = safeUri
            ? `<a class="search-hit-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
            : `<span class="search-hit-title">${escapeHtml(title)}</span>`;
        const uriHtml = document.uri
            ? `<div class="search-hit-uri">${escapeHtml(document.uri)}</div>`
            : '';
        const position = ranked ? `<span class="search-hit-position">${index + 1}</span>` : '';
        const score = ranked ? `<span class="search-hit-score">score ${Number(hit.score).toFixed(6)}</span>` : '';

        return `<article class="search-hit">
            <div class="search-hit-header"><div class="search-hit-heading">${position}${titleHtml}</div>${score}</div>
            ${uriHtml}
            <div class="search-hit-snippet">${escapeHtml(document.snippet || document.textPreview || document.id)}</div>
            <div class="search-hit-id">${escapeHtml(document.id)}</div>
        </article>`;
    }).join('') : '<div class="empty-state">Совпадений нет.</div>';
}


function renderExactSearch(response) {
    $('#exact-results').classList.remove('empty-state');
    $('#exact-results').innerHTML = exactResultCardHtml(response);
}

function renderExactComparison(response) {
    $('#exact-results').classList.remove('empty-state');
    $('#exact-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(exactResultCardHtml).join('')}</div>`;
}

function exactResultCardHtml(response) {
    const metrics = [
        ['Hits', `${response.hitCount}/${response.limit}`],
        ['Docs', `${response.matchedDocumentCount}/${response.scannedDocumentCount}`],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`],
        ['Case', response.caseSensitive ? 'sensitive' : 'insensitive']
    ];
    const hitsHtml = response.hits.length
        ? response.hits.map(exactHitHtml).join('')
        : '<div class="empty-state">Точных совпадений нет.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(exactAlgorithmName(response.algorithmId))}</h3>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${hitsHtml}
    </article>`;
}

function exactHitHtml(hit) {
    const document = hit.document;
    const title = document.title || document.id;
    const safeUri = safeExternalUrl(document.uri);
    const titleHtml = safeUri
        ? `<a class="exact-hit-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
        : `<span class="exact-hit-title">${escapeHtml(title)}</span>`;

    return `<div class="exact-hit">
        <div class="exact-hit-meta"><span>${titleHtml}</span><span>${hit.startOffset}..${hit.endOffset}</span></div>
        <div class="exact-hit-snippet">${escapeHtml(hit.snippet)}</div>
        <div class="search-hit-id">${escapeHtml(document.id)}</div>
    </div>`;
}

function exactAlgorithmName(algorithmId) {
    const names = {
        'naive-exact-search': 'Naive exact search',
        'boyer-moore-exact-search': 'Boyer-Moore exact search'
    };
    return names[algorithmId] || algorithmId;
}

function renderPatternSearch(response) {
    $('#pattern-results').classList.remove('empty-state');
    $('#pattern-results').innerHTML = patternResultCardHtml(response);
}

function renderPatternComparison(response) {
    $('#pattern-results').classList.remove('empty-state');
    $('#pattern-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(patternResultCardHtml).join('')}</div>`;
}

function patternResultCardHtml(response) {
    const metrics = [
        ['Hits', `${response.hitCount}/${response.limit}`],
        ['Total', response.totalMatchCount],
        ['Docs', `${response.matchedDocumentCount}/${response.scannedDocumentCount}`],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`],
        ['Patterns', response.patterns.length],
        ['Case', response.caseSensitive ? 'sensitive' : 'insensitive']
    ];
    const patternsHtml = `<div class="pattern-list">${response.patterns.map(pattern => `<code>${escapeHtml(pattern)}</code>`).join('')}</div>`;
    const hitsHtml = response.hits.length
        ? response.hits.map(patternHitHtml).join('')
        : '<div class="empty-state">Совпадений по словарю нет.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(multiPatternAlgorithmName(response.algorithmId))}</h3>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${patternsHtml}
        ${hitsHtml}
    </article>`;
}

function patternHitHtml(hit) {
    const document = hit.document;
    const title = document.title || document.id;
    const safeUri = safeExternalUrl(document.uri);
    const titleHtml = safeUri
        ? `<a class="exact-hit-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
        : `<span class="exact-hit-title">${escapeHtml(title)}</span>`;

    return `<div class="exact-hit">
        <div class="exact-hit-meta"><span>${titleHtml}</span><span>${escapeHtml(hit.pattern)} · ${hit.startOffset}..${hit.endOffset}</span></div>
        <div class="exact-hit-snippet">${escapeHtml(hit.snippet)}</div>
        <div class="search-hit-id">${escapeHtml(document.id)}</div>
    </div>`;
}

function multiPatternAlgorithmName(algorithmId) {
    const names = {
        'naive-multi-pattern-search': 'Naive multi-pattern search',
        'aho-corasick-multi-pattern-search': 'Aho-Corasick multi-pattern search'
    };
    return names[algorithmId] || algorithmId;
}

function renderContextSearch(response) {
    $('#context-results').classList.remove('empty-state');
    $('#context-results').innerHTML = contextResultCardHtml(response);
}

function renderContextComparison(response) {
    $('#context-results').classList.remove('empty-state');
    $('#context-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(contextResultCardHtml).join('')}</div>`;
}

function contextResultCardHtml(response) {
    const metrics = [
        ['Hits', `${response.hitCount}/${response.limit}`],
        ['Total', response.totalMatchCount],
        ['Docs', `${response.matchedDocumentCount}/${response.scannedDocumentCount}`],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`],
        ['Context', `${response.contextWords} words`],
        ['Case', response.caseSensitive ? 'sensitive' : 'insensitive']
    ];
    const hitsHtml = response.hits.length
        ? response.hits.map(contextHitHtml).join('')
        : '<div class="empty-state">Контекстов не найдено.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(contextAlgorithmName(response.algorithmId))}</h3>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${hitsHtml}
    </article>`;
}

function contextHitHtml(hit) {
    const document = hit.document;
    const title = document.title || document.id;
    const safeUri = safeExternalUrl(document.uri);
    const titleHtml = safeUri
        ? `<a class="exact-hit-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
        : `<span class="exact-hit-title">${escapeHtml(title)}</span>`;

    return `<div class="context-hit">
        <div class="exact-hit-meta"><span>${titleHtml}</span><span>${hit.startOffset}..${hit.endOffset}</span></div>
        <div class="kwic-row">
            <div class="kwic-left">${escapeHtml(hit.leftContext)}</div>
            <div class="kwic-match">${escapeHtml(hit.match)}</div>
            <div class="kwic-right">${escapeHtml(hit.rightContext)}</div>
        </div>
        <div class="search-hit-id">${escapeHtml(document.id)}</div>
    </div>`;
}

function contextAlgorithmName(algorithmId) {
    const names = {
        'naive-exact-search': 'Naive context search',
        'boyer-moore-exact-search': 'Boyer-Moore context search'
    };
    return names[algorithmId] || algorithmId;
}

function renderSimilaritySearch(response) {
    $('#similarity-results').classList.remove('empty-state');
    $('#similarity-results').innerHTML = similarityResultCardHtml(response);
}

function renderSimilarityComparison(response) {
    $('#similarity-results').classList.remove('empty-state');
    $('#similarity-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(similarityResultCardHtml).join('')}</div>`;
}

function similarityResultCardHtml(response) {
    const metrics = [
        ['Hits', `${response.hitCount}/${response.limit}`],
        ['Matched', response.matchedPairCount],
        ['Compared', response.comparedPairCount],
        ['Docs', response.scannedDocumentCount],
        ['Min score', Number(response.minScore).toFixed(2)],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`]
    ];
    const hitsHtml = response.hits.length
        ? response.hits.map(similarityHitHtml).join('')
        : '<div class="empty-state">Похожих пар не найдено.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(similarityAlgorithmName(response.algorithmId))}</h3>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${hitsHtml}
    </article>`;
}

function similarityHitHtml(hit) {
    const first = hit.firstDocument;
    const second = hit.secondDocument;
    return `<div class="exact-hit">
        <div class="exact-hit-meta"><span>${similarityDocumentTitleHtml(first)}</span><span>score ${Number(hit.score).toFixed(6)}</span></div>
        <div class="exact-hit-meta"><span>${similarityDocumentTitleHtml(second)}</span><span>${escapeHtml(hit.metric)}</span></div>
        <div class="exact-hit-snippet"><strong>${escapeHtml(first.textPreview || '')}</strong><br>${escapeHtml(second.textPreview || '')}</div>
        <div class="search-hit-id">${escapeHtml(first.id)} ↔ ${escapeHtml(second.id)}</div>
    </div>`;
}

function similarityDocumentTitleHtml(document) {
    const title = document.title || document.id;
    const safeUri = safeExternalUrl(document.uri);
    return safeUri
        ? `<a class="exact-hit-title" href="${escapeHtml(safeUri)}" target="_blank" rel="noopener noreferrer">${escapeHtml(title)}</a>`
        : `<span class="exact-hit-title">${escapeHtml(title)}</span>`;
}

function similarityAlgorithmName(algorithmId) {
    const names = {
        'simhash-document-similarity': 'SimHash document similarity',
        'jaccard-token-similarity': 'Jaccard token similarity'
    };
    return names[algorithmId] || algorithmId;
}

function renderCorpusStatistics(response) {
    $('#corpus-statistics-results').classList.remove('empty-state');
    $('#corpus-statistics-results').innerHTML = corpusStatisticsCardHtml(response);
}

function renderCorpusStatisticsComparison(response) {
    $('#corpus-statistics-results').classList.remove('empty-state');
    $('#corpus-statistics-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(corpusStatisticsCardHtml).join('')}</div>`;
}

function corpusStatisticsCardHtml(response) {
    const metrics = [
        ['Docs', response.documentCount],
        ['Tokens', Number(response.totalTokenCount).toLocaleString('ru-RU')],
        ['Unique', Number(response.uniqueTermEstimate).toLocaleString('ru-RU')],
        ['Top terms', `${response.topTermCount}/${response.topTermLimit}`],
        ['Memory', formatBytes(response.memoryBytesApprox)],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`]
    ];
    const termsHtml = response.topTerms.length
        ? `<div class="corpus-term-list">${response.topTerms.map(corpusTermHtml).join('')}</div>`
        : '<div class="empty-state">Термы не найдены.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(corpusStatisticsAlgorithmName(response.algorithmId))}</h3>
        <p class="muted">${escapeHtml(response.summary || '')}</p>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${termsHtml}
    </article>`;
}

function corpusTermHtml(term) {
    return `<div class="corpus-term"><code>${escapeHtml(term.term)}</code><span>${Number(term.count).toLocaleString('ru-RU')}</span></div>`;
}

function corpusStatisticsAlgorithmName(algorithmId) {
    const names = {
        'exact-corpus-statistics': 'Exact HashMap corpus statistics',
        'sketch-corpus-statistics': 'HyperLogLog + Count-Min Sketch'
    };
    return names[algorithmId] || algorithmId;
}

function renderVectorSearch(response) {
    $('#vector-search-results').classList.remove('empty-state');
    $('#vector-search-results').innerHTML = vectorSearchCardHtml(response);
}

function renderVectorSearchComparison(response) {
    $('#vector-search-results').classList.remove('empty-state');
    $('#vector-search-results').innerHTML = `<div class="exact-comparison-grid">${response.results.map(vectorSearchCardHtml).join('')}</div>`;
}

function vectorSearchCardHtml(response) {
    const metrics = [
        ['Hits', `${response.hitCount}/${response.limit}`],
        ['Docs', response.scannedDocumentCount],
        ['Time', `${Number(response.elapsedMillis).toFixed(3)} ms`]
    ];
    const hitsHtml = response.hits.length
        ? response.hits.map(vectorHitHtml).join('')
        : '<div class="empty-state">Результаты не найдены.</div>';

    return `<article class="exact-result-card">
        <h3>${escapeHtml(vectorAlgorithmName(response.algorithmId))}</h3>
        <p class="muted">${escapeHtml(response.summary || '')}</p>
        <div class="exact-metrics">${metrics.map(([label, value]) => `<div class="exact-metric"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>
        ${hitsHtml}
    </article>`;
}

function vectorHitHtml(hit) {
    const document = hit.document;
    return `<div class="exact-hit">
        <div class="exact-hit-meta"><span>${similarityDocumentTitleHtml(document)}</span><span>score ${Number(hit.score).toFixed(6)}</span></div>
        <div class="exact-hit-snippet">${escapeHtml(document.textPreview || '')}</div>
        <div class="search-hit-id">${escapeHtml(document.id)} · ${escapeHtml(hit.explanation || '')}</div>
    </div>`;
}

function vectorAlgorithmName(algorithmId) {
    const names = {
        'hashing-vector-search': 'Hashing vector cosine',
        'tfidf-vector-search': 'TF-IDF vector cosine'
    };
    return names[algorithmId] || algorithmId;
}

function formatBytes(value) {
    const bytes = Number(value || 0);
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
}

function isTaskActive(run) {
    return ['QUEUED', 'RUNNING'].includes(run.state);
}

function benchmarkOperationName(value) {
    const names = {
        queryOnlyCount: 'Query-only count',
        fullMaterialization: 'Полная материализация',
        selectTopK: 'Выбор top-k',
        buildWithReusedExecutor: 'Переиспользуемый executor',
        buildWithColdExecutor: 'Новый executor на batch'
    };
    return names[value] || value;
}

function benchmarkAlgorithmName(value) {
    const names = {
        sorted: 'Sorted postings',
        hash: 'HashSet postings',
        lucene: 'Apache Lucene',
        'full-sort': 'Полная сортировка',
        'bounded-heap': 'Ограниченная heap'
    };
    return names[value] || value;
}

function benchmarkParamName(key) {
    const names = {
        mode: 'режим',
        documentCount: 'документы',
        queryCount: 'запросы',
        candidateCount: 'кандидаты',
        limit: 'k',
        parallelism: 'потоки'
    };
    return names[key] || key;
}

function benchmarkParamsText(params) {
    return Object.entries(params)
        .sort(([left], [right]) => left.localeCompare(right))
        .map(([key, value]) => `${benchmarkParamName(key)}=${value}`)
        .join(' · ');
}

function normalizeBenchmarkResult(entry) {
    const benchmark = String(entry.benchmark || 'benchmark');
    const operation = benchmark.substring(benchmark.lastIndexOf('.') + 1);
    const params = { ...(entry.params || {}) };
    let label;
    let groupTitle;

    if (params.engine !== undefined) {
        label = benchmarkAlgorithmName(params.engine);
        delete params.engine;
        groupTitle = `${benchmarkOperationName(operation)} · ${benchmarkParamsText(params)}`;
    } else if (params.algorithmId !== undefined) {
        label = benchmarkAlgorithmName(params.algorithmId);
        delete params.algorithmId;
        groupTitle = `${benchmarkOperationName(operation)} · ${benchmarkParamsText(params)}`;
    } else {
        label = benchmarkOperationName(operation);
        groupTitle = benchmarkParamsText(params) || 'Параметры по умолчанию';
    }

    const metric = entry.primaryMetric || {};
    return {
        groupTitle,
        label,
        score: Number(metric.score),
        error: Number(metric.scoreError),
        unit: metric.scoreUnit || '',
        mode: entry.mode || '',
        forks: entry.forks,
        warmupIterations: entry.warmupIterations,
        measurementIterations: entry.measurementIterations
    };
}

function benchmarkGroupsHtml(results) {
    const normalized = results
        .map(normalizeBenchmarkResult)
        .filter(result => Number.isFinite(result.score));
    const groups = new Map();

    normalized.forEach(result => {
        if (!groups.has(result.groupTitle)) groups.set(result.groupTitle, []);
        groups.get(result.groupTitle).push(result);
    });

    return [...groups.entries()].map(([title, rows]) => {
        rows.sort((left, right) => left.score - right.score);
        const best = rows[0]?.score || 1;

        return `<section class="benchmark-group">
            <h4>${escapeHtml(title)}</h4>
            ${rows.map((row, index) => {
                const speed = row.score > 0 ? best / row.score : 1;
                const slower = best > 0 ? row.score / best : 1;
                const width = Math.max(4, Math.min(100, speed * 100));
                const error = Number.isFinite(row.error) ? ` ± ${formatBenchmarkNumber(row.error)}` : '';
                return `<div class="benchmark-row">
                    <div class="benchmark-label"><strong>${escapeHtml(row.label)}</strong>${index === 0 ? '<span class="benchmark-best">BEST</span>' : ''}</div>
                    <div class="benchmark-bar-track" title="Относительная скорость"><div class="benchmark-bar" style="width:${width.toFixed(2)}%"></div></div>
                    <div class="benchmark-value"><strong>${formatBenchmarkNumber(row.score)}${escapeHtml(error)} ${escapeHtml(row.unit)}</strong><span>${index === 0 ? 'базовый результат' : `×${slower.toFixed(2)} медленнее`}</span></div>
                </div>`;
            }).join('')}
        </section>`;
    }).join('');
}

function formatBenchmarkNumber(value) {
    if (!Number.isFinite(value)) return '—';
    if (Math.abs(value) >= 100) return value.toFixed(1);
    if (Math.abs(value) >= 10) return value.toFixed(2);
    return value.toFixed(3);
}

function benchmarkCardHtml(benchmark) {
    const active = ['QUEUED', 'RUNNING'].includes(benchmark.state);
    const hasResults = Array.isArray(benchmark.results) && benchmark.results.length > 0;
    const displayState = benchmark.state || (hasResults ? 'READY' : 'NOT_RUN');
    const first = hasResults ? benchmark.results[0] : null;
    const resultMeta = hasResults
        ? `<div class="benchmark-result-meta">
            <span>Обновлено: ${formatDate(benchmark.resultUpdatedAt)}</span>
            <span>Forks: ${escapeHtml(first.forks ?? '—')}</span>
            <span>Warmup: ${escapeHtml(first.warmupIterations ?? '—')}</span>
            <span>Measurement: ${escapeHtml(first.measurementIterations ?? '—')}</span>
          </div>`
        : '';
    const body = hasResults
        ? `<div class="benchmark-groups">${benchmarkGroupsHtml(benchmark.results)}</div>`
        : `<div class="benchmark-empty">Результатов пока нет. Запустите быстрый JMH-профиль.</div>`;

    return `<article class="benchmark-card" data-benchmark-id="${escapeHtml(benchmark.taskId)}">
        <div class="benchmark-card-header">
            <div><p class="eyebrow">Existing JMH benchmark</p><h3>${escapeHtml(benchmark.title)}</h3><p class="muted">${escapeHtml(benchmark.description)}</p></div>
            <div class="benchmark-actions"><span class="benchmark-state ${escapeHtml(displayState)}">${escapeHtml(displayState)}</span><button class="button primary benchmark-start" data-task-id="${escapeHtml(benchmark.taskId)}" ${active ? 'disabled' : ''}>${active ? 'Выполняется…' : 'Запустить'}</button></div>
        </div>
        ${resultMeta}
        ${body}
    </article>`;
}

async function loadComparison({ schedulePolling = true } = {}) {
    const benchmarks = await api('/api/benchmarks');
    $('#benchmark-list').innerHTML = benchmarks.length
        ? benchmarks.map(benchmarkCardHtml).join('')
        : '<div class="panel empty-state">Benchmark demo отключён. Установите web.development-tasks.enabled=true и запускайте Web UI только на 127.0.0.1.</div>';

    $$('.benchmark-start').forEach(button => button.addEventListener('click', async () => {
        button.disabled = true;
        try {
            const run = await api(`/api/tasks/run/${encodeURIComponent(button.dataset.taskId)}`, { method: 'POST' });
            notify(`Benchmark «${run.title}» запущен.`);
            await loadComparison();
        } catch (error) {
            notify(error.message, true);
            button.disabled = false;
        }
    }));

    if (schedulePolling) {
        scheduleComparisonPolling(benchmarks.some(isTaskActive));
    }

    return benchmarks;
}

function scheduleComparisonPolling(enabled) {
    clearTimeout(state.comparisonPoll);
    state.comparisonPoll = null;

    if (!enabled) return;

    state.comparisonPoll = setTimeout(async () => {
        try {
            const benchmarks = await loadComparison({ schedulePolling: false });
            scheduleComparisonPolling(benchmarks.some(isTaskActive));
        } catch (error) {
            console.error(error);
            scheduleComparisonPolling(true);
        }
    }, 1200);
}

async function loadTasks({ schedulePolling = true } = {}) {
    const [definitions, runs] = await Promise.all([api('/api/tasks/definitions'), api('/api/tasks')]);
    $('#task-definitions').innerHTML = definitions.length ? definitions.map(task => `<div class="task-definition"><div><strong>${escapeHtml(task.title)}</strong><span>${escapeHtml(task.description)}</span></div><button class="button primary task-start" data-task-id="${escapeHtml(task.id)}">Запустить</button></div>`).join('') : '<div class="empty-state">Development tasks отключены в конфигурации.</div>';
    $$('.task-start').forEach(button => button.addEventListener('click', () => startTask(button.dataset.taskId, button)));
    renderTaskRuns(runs);

    if (schedulePolling) {
        scheduleTaskPolling(runs.some(isTaskActive));
    }

    return runs;
}

function renderTaskRuns(runs) {
    $('#task-runs').innerHTML = runs.length ? runs.map(run => `<div class="task-run ${run.runId === state.selectedTaskRunId ? 'selected' : ''}" data-run-id="${escapeHtml(run.runId)}"><div class="task-run-header"><strong>${escapeHtml(run.title)}</strong><span class="task-state ${run.state}">${run.state}</span></div><span class="muted">${formatDate(run.createdAt)}</span></div>`).join('') : '<div class="empty-state">Запусков пока нет.</div>';
    $$('.task-run').forEach(node => node.addEventListener('click', () => selectTask(node.dataset.runId)));
}

async function startTask(taskId, button) {
    button.disabled = true;
    try {
        const run = await api(`/api/tasks/run/${encodeURIComponent(taskId)}`, { method: 'POST' });
        state.selectedTaskRunId = run.runId;
        notify(`Задача «${run.title}» поставлена в очередь.`);
        await loadTasks();
        await selectTask(run.runId);
    } catch (error) { notify(error.message, true); }
    finally { button.disabled = false; }
}

function updateTaskRunCard(run) {
    const card = $$('.task-run').find(node => node.dataset.runId === run.runId);
    if (!card) {
        return;
    }

    const stateNode = card.querySelector('.task-state');
    if (stateNode) {
        stateNode.textContent = run.state;
        stateNode.className = `task-state ${run.state}`;
    }
}

async function selectTask(runId, { schedulePolling = true } = {}) {
    state.selectedTaskRunId = runId;
    const run = await api(`/api/tasks/${encodeURIComponent(runId)}`);

    updateTaskRunCard(run);

    $('#task-log-title').textContent = run.title;
    const log = $('#task-log');
    log.textContent = run.log || 'Ожидание запуска…';
    log.scrollTop = log.scrollHeight;

    const cancel = $('#cancel-task');
    cancel.classList.toggle('hidden', !isTaskActive(run));
    cancel.dataset.runId = runId;

    $$('.task-run').forEach(node => node.classList.toggle('selected', node.dataset.runId === runId));

    if (schedulePolling) {
        scheduleTaskPolling(isTaskActive(run));
    }

    return run;
}

function scheduleTaskPolling(enabled) {
    clearTimeout(state.taskPoll);
    state.taskPoll = null;

    if (!enabled) {
        return;
    }

    state.taskPoll = setTimeout(async () => {
        try {
            const runs = await loadTasks({
                schedulePolling: false
            });

            let selectedRun = null;
            if (state.selectedTaskRunId) {
                selectedRun = await selectTask(
                        state.selectedTaskRunId,
                        { schedulePolling: false }
                );
            }

            const selectedRunId = selectedRun?.runId;
            const anotherRunIsActive = runs.some(run =>
                    run.runId !== selectedRunId
                    && isTaskActive(run)
            );
            const selectedRunIsActive =
                    selectedRun !== null
                    && isTaskActive(selectedRun);

            scheduleTaskPolling(
                    anotherRunIsActive || selectedRunIsActive
            );
        } catch (error) {
            console.error(error);
            scheduleTaskPolling(true);
        }
    }, 1200);
}

function safeExternalUrl(value) {
    if (!value) return null;
    try {
        const url = new URL(value);
        return ['http:', 'https:'].includes(url.protocol) ? url.href : null;
    } catch {
        return null;
    }
}

function escapeHtml(value) { return String(value ?? '').replace(/[&<>'"]/g, ch => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[ch])); }
function shortName(value) { const parts = String(value).split('.'); return parts[parts.length - 1]; }
function formatDate(value) { return value ? new Date(value).toLocaleString('ru-RU') : '—'; }

$('#navigation').addEventListener('click', event => { const button = event.target.closest('[data-page]'); if (button) navigate(button.dataset.page); });
$('#refresh-button').addEventListener('click', async () => { try { await loadStatus(); notify('Данные обновлены.'); } catch (error) { notify(error.message, true); } });
$('#reload-sources').addEventListener('click', () => loadSources().catch(error => notify(error.message, true)));
$('#reload-documents').addEventListener('click', () => loadDocuments().catch(error => notify(error.message, true)));
$('#reload-tasks').addEventListener('click', () => loadTasks().catch(error => notify(error.message, true)));
$('#reload-benchmarks').addEventListener('click', () => loadComparison().catch(error => notify(error.message, true)));

$('#boolean-search-form').addEventListener('submit', async event => { event.preventDefault(); try { renderSearch(await api('/api/search/boolean', { method: 'POST', body: formData(event.currentTarget) }), false); } catch (error) { notify(error.message, true); } });
$('#ranked-search-form').addEventListener('submit', async event => { event.preventDefault(); try { renderSearch(await api('/api/search/ranked', { method: 'POST', body: formData(event.currentTarget) }), true); } catch (error) { notify(error.message, true); } });

$('#exact-search-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderExactSearch(await api('/api/search/exact', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#exact-compare-button').addEventListener('click', async event => {
    const form = $('#exact-search-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderExactComparison(await api('/api/search/exact/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});

$('#pattern-search-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderPatternSearch(await api('/api/search/patterns', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#pattern-compare-button').addEventListener('click', async event => {
    const form = $('#pattern-search-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderPatternComparison(await api('/api/search/patterns/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});
$('#context-search-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderContextSearch(await api('/api/search/context', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#context-compare-button').addEventListener('click', async event => {
    const form = $('#context-search-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderContextComparison(await api('/api/search/context/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});

$('#similarity-search-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderSimilaritySearch(await api('/api/search/similar', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#similarity-compare-button').addEventListener('click', async event => {
    const form = $('#similarity-search-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderSimilarityComparison(await api('/api/search/similar/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});

$('#corpus-statistics-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderCorpusStatistics(await api('/api/statistics/corpus', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#corpus-statistics-compare-button').addEventListener('click', async event => {
    const form = $('#corpus-statistics-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderCorpusStatisticsComparison(await api('/api/statistics/corpus/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});

$('#vector-search-form').addEventListener('submit', async event => {
    event.preventDefault();
    try {
        renderVectorSearch(await api('/api/search/vector', {
            method: 'POST',
            body: formData(event.currentTarget)
        }));
    } catch (error) {
        notify(error.message, true);
    }
});
$('#vector-search-compare-button').addEventListener('click', async event => {
    const form = $('#vector-search-form');
    const button = event.currentTarget;
    button.disabled = true;
    try {
        renderVectorSearchComparison(await api('/api/search/vector/compare', {
            method: 'POST',
            body: formData(form)
        }));
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});

$('#document-form').addEventListener('submit', async event => {
    event.preventDefault();

    const form = event.currentTarget;
    const button = form.querySelector('button');
    const body = formData(form);

    button.disabled = true;

    try {
        const result = await api('/api/documents', {
            method: 'POST',
            body
        });

        notify(`Документ ${result.indexed.id} проиндексирован.`);
        form.reset();
        await loadStatus();
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});
$('#import-form').addEventListener('submit', async event => { event.preventDefault(); const button = event.currentTarget.querySelector('button'); button.disabled = true; try { const report = await api('/api/documents/import', { method: 'POST', body: formData(event.currentTarget) }); $('#indexing-report').classList.remove('hidden'); $('#indexing-report').innerHTML = [['Документы', report.documentCount], ['Workers', report.workerCount], ['Сегменты', report.segmentCount], ['Analysis', `${report.analysisMillis.toFixed(3)} ms`], ['Merge', `${report.mergeMillis.toFixed(3)} ms`], ['Save', `${report.saveMillis.toFixed(3)} ms`], ['Total', `${report.totalMillis.toFixed(3)} ms`]].map(([label,value]) => `<div class="report-value"><span>${label}</span><strong>${value}</strong></div>`).join(''); notify(`Импортирован файл ${report.filename}.`); await loadStatus(); } catch (error) { notify(error.message, true); } finally { button.disabled = false; } });
$('#save-button').addEventListener('click', async event => {
    const button = event.currentTarget;
    button.disabled = true;

    try {
        const report = await api('/api/storage/save', {
            method: 'POST'
        });

        $('#save-result').textContent =
                `Сохранено ${report.documentCount} документов: ${report.location}`;
        notify('Snapshot сохранён.');
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
});
$('#cancel-task').addEventListener('click', async event => {
    const runId = event.currentTarget.dataset.runId;

    try {
        await api(`/api/tasks/${encodeURIComponent(runId)}/cancel`, {
            method: 'POST'
        });
        await loadTasks();
        await selectTask(runId);
    } catch (error) {
        notify(error.message, true);
    }
});
$('#shutdown-button').addEventListener('click', async () => { if (!confirm('Остановить веб-сервер и завершить приложение?')) return; try { await api('/api/system/shutdown', { method: 'POST' }); notify('Сервер останавливается…'); } catch (error) { notify(error.message, true); } });

Promise.all([loadStatus(), loadPlugins()]).catch(error => notify(error.message, true));
