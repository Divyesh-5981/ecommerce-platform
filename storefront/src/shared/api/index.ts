import 'server-only';
import { settings } from '@/shared/config/settings';

import { connect } from './connection';
import { createShop } from './shop';

export { ApiFailure, type FailureCode, type FieldProblem } from './failure';
export { guestAddress } from './guest';

export const shop = createShop(connect(settings));
