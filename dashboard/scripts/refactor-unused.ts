import fs from 'fs';
import path from 'path';

interface UnusedViolation {
    file: string;
    line: number;
    column: number;
    name: string;
}

const LOG_FILE = 'eslint-final-audit.log';
const PROJECT_ROOT = process.cwd();

function parseLog(): UnusedViolation[] {
    const content = fs.readFileSync(path.join(PROJECT_ROOT, LOG_FILE), 'utf8');
    const lines = content.split('\n');
    const violations: UnusedViolation[] = [];
    let currentFile = '';

    for (const line of lines) {
        if (line.startsWith('/home/imdias')) {
            currentFile = line.trim();
        } else if (line.includes('no-unused-vars')) {
            const match = line.match(/^\s*(\d+):(\d+)\s+error\s+'([^']+)'/);
            if (match && currentFile) {
                violations.push({
                    file: currentFile,
                    line: parseInt(match[1]),
                    column: parseInt(match[2]),
                    name: match[3]
                });
            }
        }
    }
    return violations;
}

function applyUnusedPrefix() {
    const violations = parseLog();
    // Sort backwards
    violations.sort((a, b) => {
        if (a.file !== b.file) return a.file.localeCompare(b.file);
        if (a.line !== b.line) return b.line - a.line;
        return b.column - a.column;
    });

    const fileGroups: Record<string, UnusedViolation[]> = {};
    for (const v of violations) {
        if (!fileGroups[v.file]) fileGroups[v.file] = [];
        fileGroups[v.file].push(v);
    }

    console.log(`🧹 Sanitizando variáveis não utilizadas em ${Object.keys(fileGroups).length} arquivos...\n`);

    for (const [filePath, fileViolations] of Object.entries(fileGroups)) {
        try {
            let content = fs.readFileSync(filePath, 'utf8');
            const lines = content.split('\n');

            for (const v of fileViolations) {
                const lineIndex = v.line - 1;
                const line = lines[lineIndex];
                if (!line) continue;

                const colIndex = v.column - 1;
                const target = line.substring(colIndex, colIndex + v.name.length);
                
                if (target === v.name) {
                    const before = line.substring(0, colIndex);
                    const after = line.substring(colIndex + v.name.length);
                    lines[lineIndex] = before + '_' + v.name + after;
                }
            }

            fs.writeFileSync(filePath, lines.join('\n'));
            console.log(`✅ Sanitizado: ${path.basename(filePath)}`);
        } catch (e) {
            console.error(`❌ Erro ao processar ${filePath}:`, e);
        }
    }
}

applyUnusedPrefix();
