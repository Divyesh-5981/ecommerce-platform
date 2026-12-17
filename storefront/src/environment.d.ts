declare namespace NodeJS {
  interface ProcessEnv {
    /** Next.js replaces it while building, and only when it is written with a dot. */
    readonly NEXT_RUNTIME?: 'nodejs' | 'edge';
  }
}
