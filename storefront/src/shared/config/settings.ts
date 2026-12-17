import 'server-only';
import { readSettings } from './settings-schema';

export const settings = readSettings(process.env);
