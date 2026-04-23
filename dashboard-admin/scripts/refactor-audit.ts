import fs from 'fs';
import path from 'path';

interface Violation {
    file: string;
    line: number;
    column: number;
    currentName: string;
}

const LOG_FILE = 'eslint-full-audit.log';
const PROJECT_ROOT = process.cwd();

function parseLog(): Violation[] {
    const content = fs.readFileSync(path.join(PROJECT_ROOT, LOG_FILE), 'utf8');
    const lines = content.split('\n');
    const violations: Violation[] = [];
    let currentFile = '';

    for (const line of lines) {
        if (line.startsWith('/home/imdias')) {
            currentFile = line.trim();
        } else if (line.includes('id-length')) {
            const match = line.match(/^\s*(\d+):(\d+)\s+error\s+Identifier name '([^']+)'/);
            if (match && currentFile) {
                violations.push({
                    file: currentFile,
                    line: parseInt(match[1]),
                    column: parseInt(match[2]),
                    currentName: match[3]
                });
            }
        }
    }
    return violations;
}

function suggestName(violation: Violation, lineContent: string): string {
    const name = violation.currentName;
    const lowerLine = lineContent.toLowerCase();
    const fileName = violation.file.toLowerCase();

    // 1. Core Component and API naming
    if (name === 'App' && lineContent.includes('function App')) return 'DashboardApp';
    if (name === 'api' && fileName.includes('api/axios')) return 'apiClient';
    if (name === '_') return 'unused';
    if (name === 'i' && (lowerLine.includes('.map') || lowerLine.includes('.foreach'))) return 'index';

    // 2. Exceptions and Errors
    if (name === 'e' || name === 'err') {
        if (lineContent.includes('catch')) return 'exception';
        if (lowerLine.includes('onchange') || lowerLine.includes('onclick') || lowerLine.includes('=>')) return 'event';
        return 'error';
    }

    // 3. Domain Specific Logic
    if (fileName.includes('media') || fileName.includes('gallery')) {
        if (name === 'm') return 'media';
    }
    
    if (fileName.includes('shipping') || fileName.includes('envio') || fileName.includes('mandabem')) {
        if (name === 'c') return 'carrier';
        if (name === 'r') return 'rule';
    }

    // 4. Iterators based on common collection names
    if (lowerLine.includes('products.map') || lowerLine.includes('products.filter')) return 'product';
    if (lowerLine.includes('categories.map') || lowerLine.includes('categories.filter')) return 'category';
    if (lowerLine.includes('items.map') || lowerLine.includes('items.filter')) return 'item';
    if (lowerLine.includes('orders.map') || lowerLine.includes('orders.filter')) return 'order';
    if (lowerLine.includes('variants.map') || lowerLine.includes('variants.filter')) return 'variant';
    if (lowerLine.includes('rules.map') || lowerLine.includes('rules.filter')) return 'rule';
    if (lowerLine.includes('uf_list.map')) return 'stateCode';

    // 5. Common abbreviations
    const mappings: Record<string, string> = {
        'p': 'product',
        'c': 'category',
        'v': 'variant',
        'm': 'message',
        's': 'service',
        't': 'tenant',
        'q': 'query',
        'res': 'response',
        'val': 'value',
        'idx': 'index',
        'btn': 'button',
        'msg': 'message',
        'cat': 'category',
        'opt': 'option',
        'ref': 'reference',
        'cfg': 'config'
    };

    if (mappings[name]) {
        // Contextual override
        if (fileName.includes('product') && name === 'p') return 'product';
        if (fileName.includes('category') && name === 'c') return 'category';
        if (fileName.includes('order') && name === 'o') return 'order';
        if (fileName.includes('variant') && name === 'v') return 'variant';
        if (fileName.includes('toast') && name === 't') return 'toast';
        return mappings[name];
    }

    return name.length < 4 ? `${name}Param` : name;
}

async function runAudit() {
    const violations = parseLog();
    console.log(`🔍 Analisando ${violations.length} violações de id-length...\n`);

    const report: string[] = ['# Relatório de Impacto de Refactoring - dashboard-admin\n'];
    report.push('| Arquivo | Linha | De | Para | Contexto |');
    report.push('| :--- | :--- | :--- | :--- | :--- |');

    for (const v of violations) {
        try {
            const fileLines = fs.readFileSync(v.file, 'utf8').split('\n');
            const lineContent = fileLines[v.line - 1] || '';
            const newName = suggestName(v, lineContent);

            if (newName !== v.currentName) {
                const cleanContext = lineContent.trim().substring(0, 50).replace(/\|/g, '\\|');
                report.push(`| ${path.basename(v.file)} | ${v.line} | \`${v.currentName}\` | **\`${newName}\`** | \`${cleanContext}...\` |`);
            }
        } catch (_e) {
            // Skip files that might have been deleted or inaccessible
        }
    }

    fs.writeFileSync('refactor-report.md', report.join('\n'));
    console.log('✅ Relatório gerado com sucesso: refactor-report.md');
}

runAudit();
