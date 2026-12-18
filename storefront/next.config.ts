import type { NextConfig } from 'next';

import { staticSecurityHeaders } from './src/shared/config/security-headers';

const nextConfig: NextConfig = {
  poweredByHeader: false,
  reactStrictMode: true,
  typedRoutes: true,
  images: {
    loader: 'custom',
    loaderFile: './src/shared/ui/photo-loader.ts',
    // The same widths as PHOTO_WIDTHS, so every address in srcset is a file that exists.
    deviceSizes: [640, 800, 960],
    imageSizes: [320],
  },
  headers: async () => [{ source: '/:path*', headers: staticSecurityHeaders }],
};

export default nextConfig;
