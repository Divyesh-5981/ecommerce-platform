import { defineConfig } from 'oxfmt';

export default defineConfig({
  printWidth: 100,
  singleQuote: true,
  sortImports: true,
  sortTailwindcss: true,
  ignorePatterns: ['pnpm-lock.yaml', 'next-env.d.ts', 'openapi/**', 'src/shared/api/generated/**'],
});
