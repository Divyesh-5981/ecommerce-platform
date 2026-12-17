import { z } from 'zod';

const settingsSchema = z.object({
  SITE_URL: z.url({ protocol: /^https?$/ }),
});

export type Settings = z.infer<typeof settingsSchema>;

export function readSettings(source: Record<string, string | undefined>): Settings {
  const result = settingsSchema.safeParse(source);
  if (!result.success) {
    throw new Error(
      `The settings are wrong. Compare your .env with .env.example.\n${z.prettifyError(result.error)}`,
    );
  }
  return result.data;
}
