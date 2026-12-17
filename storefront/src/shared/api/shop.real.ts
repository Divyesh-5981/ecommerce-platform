import { z } from 'zod';

import { connect } from './connection';
import { createShop } from './shop';
import { describeShop } from './testing/shop-contract';

const settings = z
  .object({
    SHOP_URL: z.url().default('http://127.0.0.1:8000'),
    LOGIN_URL: z.url().default('http://localhost:8180/realms/shop'),
    SMOKE_CUSTOMER_SECRET: z.string(),
    STOREFRONT_GATEWAY_KEY: z.string(),
  })
  .parse(process.env);

const shop = createShop(
  connect({
    API: 'real',
    API_URL: settings.SHOP_URL,
    STOREFRONT_GATEWAY_KEY: settings.STOREFRONT_GATEWAY_KEY,
    SITE_URL: 'http://localhost:3000',
  }),
);

async function logIn(): Promise<string> {
  const answer = await fetch(`${settings.LOGIN_URL}/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({
      grant_type: 'client_credentials',
      client_id: 'smoke-customer',
      client_secret: settings.SMOKE_CUSTOMER_SECRET,
    }),
  });
  return z.object({ access_token: z.string() }).parse(await answer.json()).access_token;
}

describeShop('real API', shop, logIn);
