import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import tseslint from 'typescript-eslint'
import { defineConfig } from 'eslint/config'

export default defineConfig([
  { ignores: ['dist', 'coverage', 'tests-e2e', 'node_modules', '*.config.ts', '*.config.js'] },
  ...tseslint.configs.recommended,
  {
    files: ['**/*.{js,jsx,ts,tsx}'],
    extends: [
      js.configs.recommended,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    languageOptions: {
      ecmaVersion: 2020,
      globals: {
        ...globals.browser,
        ...globals.node,
        ...globals.jest,
      },
      parserOptions: {
        ecmaVersion: 'latest',
        ecmaFeatures: { jsx: true },
        sourceType: 'module',
      },
    },
rules: {
      'no-unused-vars': ['error', { varsIgnorePattern: '^[A-Z_]', argsIgnorePattern: '^_' }],
      '@typescript-eslint/no-unused-vars': ['warn', { argsIgnorePattern: '^_' }],
      '@typescript-eslint/no-explicit-any': ['off'],
      // react-refresh warnings only
      'react-refresh/only-export-components': ['warn'],
      // Minimum 4 characters for identifiers
      'id-length': ['error', {
        min: 4, 
        // Common exceptions
        exceptions: [
          // Imports & config
          'js', 'jsx', 'ts', 'tsx', 'to', 'do', 'io',
          // Loop indices
          'i', 'j', 'k', 'x', 'y', 'z', 'n', 'r',
          // Common short vars
          'id', 'e', 'err', 'msg', 'App', 'get', 'set', 'use', 'min', 'max',
          // Test vars  
          'it', 'el', 'url', 'key', 'btn', 'img', 'alt', 'nav', 'cvv', 'src', 'has', 'h1', 'h2',
          'faq', 'lcp',
          // Code patterns
          'cep', 'acc', 'opt', 'qty', 'cat', 'col',
          // Destructuring patterns
          'a', 'b', 'c', 'd', 'p', 's', 'v', 'o', 'mp', 'tc', 
          // Common code patterns
          'api', 'SEO', 'req', 'ok', 'top', 'pix', 'idx', 'vId', 'm', 'sum', 'uf', 'rua',
          'utm', 'def', 'add', 'day', 'cor', 'cf', 'val',
          // API & Response patterns
          'res', 'bin', 'sub', 'ui', 'ref', 'pp', 'sku', 'now', 'avg', 't',
          // Other common
          'tf', 'red', 'raw', 'put', 'MP', 'l', 'FAQ', 'f', 'ext', 'elo', 'ctx', 'cn', 'age', 'u',
          '_'
        ],
      }],
    },
  },
])
