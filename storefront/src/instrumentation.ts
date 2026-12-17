/** Runs once at the start. A missing setting stops the server here, and not at the first customer. */
export async function register(): Promise<void> {
  await import('./shared/config/settings');
}
