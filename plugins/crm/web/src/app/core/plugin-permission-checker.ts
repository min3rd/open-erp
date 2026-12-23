function readPermissions(): string[] {
  try {
    const token = localStorage.getItem('openerp_token');
    if (!token) {
      return [];
    }
    const payload = token.split('.')[1]?.replace(/-/g, '+').replace(/_/g, '/');
    const json = JSON.parse(atob(payload ?? ''));
    return Array.isArray(json?.permissions) ? json.permissions : [];
  } catch {
    return [];
  }
}

/** Functional permission check supplied to the module permission token. */
export const crmPermissionChecker = (permission?: string): boolean =>
  !permission || readPermissions().includes(permission);
