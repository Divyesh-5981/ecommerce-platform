import type { NextConfig } from 'next';

import { staticSecurityHeaders } from './src/shared/config/security-headers';

const nextConfig: NextConfig = {
  poweredByHeader: false,
  reactStrictMode: true,
  typedRoutes: true,
  headers: async () => [{ source: '/:path*', headers: staticSecurityHeaders }],
};

export default nextConfig;
