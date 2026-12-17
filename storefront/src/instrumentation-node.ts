/**
 * With a wrong setting, the server must stop. Next.js would only print the error and keep running,
 * and then it looks alive but answers nobody.
 */
export async function stopOnWrongSettings(): Promise<void> {
  try {
    await import('./shared/config/settings');
  } catch (error) {
    process.stderr.write(`${error instanceof Error ? error.message : String(error)}\n`);
    process.exit(1);
  }
}
