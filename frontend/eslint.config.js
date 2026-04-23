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
      // Strictly prohibit the use of 'any' type
      '@typescript-eslint/no-explicit-any': ['error'],
      // Minimum 4 characters for identifiers - applies to variables, functions, and parameters
      // Properties are ignored to allow Tailwind CSS classes
      'id-length': ['error', {
        min: 4,
        properties: 'never',
      }],
    },
  },
])
