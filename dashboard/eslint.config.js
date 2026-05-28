import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import tseslint from 'typescript-eslint'
import { defineConfig, globalIgnores } from 'eslint/config'

export default defineConfig([
  globalIgnores(['dist', 'coverage', 'tests-e2e', 'node_modules', '*.config.ts', '*.config.js']),
  ...tseslint.configs.recommended,
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.recommended,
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
    },
    rules: {
      // Strictly prohibit the use of 'any' type
      '@typescript-eslint/no-explicit-any': ['error'],
      // Ignore variables starting with _
      '@typescript-eslint/no-unused-vars': ['error', { 
        argsIgnorePattern: '^_',
        varsIgnorePattern: '^_',
        caughtErrorsIgnorePattern: '^_'
      }],
      // Minimum 4 characters for identifiers - applies to variables, functions, and parameters
      // Properties are ignored to allow Tailwind CSS classes
      'id-length': ['error', {
        min: 4,
        properties: 'never',
        exceptions: ['id', 'url', 'key', 'log', 'src', 'fs', 'path', 'api', 'App', 'tab', 'acc', 'age', 'loc', 'kpi', 'fmt'],
      }],
    },
  },
  {
    ignores: ['dist/**', 'node_modules/**', 'scripts/**'],
  }
])
