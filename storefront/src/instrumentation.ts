/** Runs once when the server starts. */
export async function register(): Promise<void> {
  if (process.env.NEXT_RUNTIME === 'nodejs') {
    const { stopOnWrongSettings } = await import('./instrumentation-node');
    await stopOnWrongSettings();
  }
}
