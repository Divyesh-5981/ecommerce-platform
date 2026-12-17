import { readdirSync } from 'node:fs';

import { defineConfig } from 'oxlint';

const features = readdirSync('src/features', { withFileTypes: true })
  .filter((entry) => entry.isDirectory())
  .map((entry) => entry.name);

const insideOfFeature = {
  regex: '^@/features/[^/]+/',
  message: "Import '@/features/<name>'. The other files of a feature are its own business.",
};
const aroundTheAlias = {
  regex: `^(\\.\\./)+(${['app', 'features', 'shared', ...features].join('|')})(/|$)`,
  message: "Leave your own folder only through '@/features/<name>' or '@/shared'.",
};
const pages = { regex: '^@/app/', message: 'Nobody but Next.js needs the pages.' };
const anyFeature = { regex: '^@/features/', message: 'Shared code does not know the features.' };

type Pattern = typeof pages;
const onlyAllowedImports = (
  ...patterns: Pattern[]
): { 'no-restricted-imports': ['error', { patterns: Pattern[] }] } => ({
  'no-restricted-imports': ['error', { patterns }],
});

export default defineConfig({
  plugins: [
    'typescript',
    'unicorn',
    'oxc',
    'react',
    'nextjs',
    'jsx-a11y',
    'import',
    'promise',
    'vitest',
  ],
  options: { typeAware: true },
  categories: { correctness: 'error', suspicious: 'error', perf: 'error' },
  env: { browser: true, node: true, es2024: true },
  ignorePatterns: ['.next/**', 'next-env.d.ts', 'src/shared/api/generated/**'],
  rules: {
    // The compiler writes the import itself.
    'react/react-in-jsx-scope': 'off',
    // Importing a stylesheet is meant to have an effect and no name.
    'import/no-unassigned-import': ['error', { allow: ['**/*.css', 'server-only'] }],
    'import/no-cycle': 'error',
    // "Everything but the stock" is written as { stock: _, ...rest }.
    'eslint/no-unused-vars': ['error', { ignoreRestSiblings: true, argsIgnorePattern: '^_' }],
    // Our lists are short. A copy that everybody can read is worth more than the saved moment.
    'oxc/no-map-spread': 'off',
    'react/no-danger': 'error',
    'react/rules-of-hooks': 'error',
    'react/exhaustive-deps': 'error',
    'typescript/consistent-type-imports': 'error',
    'typescript/no-explicit-any': 'error',
    'typescript/no-non-null-assertion': 'error',
    'typescript/no-floating-promises': 'error',
    'typescript/no-misused-promises': 'error',
    'typescript/switch-exhaustiveness-check': 'error',
    'eslint/no-console': 'error',
    'eslint/eqeqeq': 'error',
    'eslint/max-lines': ['error', { max: 250, skipBlankLines: true, skipComments: true }],
    ...onlyAllowedImports(insideOfFeature),
  },
  overrides: [
    {
      // A test is easier to read when its small helpers stand inside it.
      files: ['**/*.test.ts', '**/*.test.tsx', 'src/**/testing/**'],
      rules: { 'unicorn/consistent-function-scoping': 'off' },
    },
    {
      files: ['src/features/**'],
      rules: onlyAllowedImports(insideOfFeature, aroundTheAlias, pages),
    },
    {
      files: ['src/shared/**'],
      rules: onlyAllowedImports(anyFeature, aroundTheAlias, pages),
    },
  ],
});
