import { connect } from './connection';
import { createShop } from './shop';
import { describeShop } from './testing/shop-contract';

const shop = createShop(connect({ API: 'pretend', SITE_URL: 'http://localhost:3000' }));

describeShop('pretend API', shop, async () => crypto.randomUUID());
