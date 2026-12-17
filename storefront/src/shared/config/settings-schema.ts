import { z } from 'zod';

const everywhere = z.object({
  SITE_URL: z.url({ protocol: /^https?$/ }),
});

const settingsSchema = z.discriminatedUnion('API', [
  everywhere.extend({ API: z.literal('pretend') }),
  everywhere.extend({
    API: z.literal('real'),
    API_URL: z.url({ protocol: /^https?$/ }),
    STOREFRONT_GATEWAY_KEY: z.string().min(1),
  }),
]);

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
