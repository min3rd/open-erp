function moduleAssetsBaseUrl(fallback: string): string {
  const scope = globalThis as Record<string, unknown>;
  const configured = scope['OPENERP_MODULE_ASSETS_URL'];
  return typeof configured === 'string' && configured.trim() ? configured.trim().replace(/\/$/, '') : fallback;
}

export const environment = {
  production: true,
  apiBaseUrl: '',
  moduleAssetsBaseUrl: moduleAssetsBaseUrl('')
};
