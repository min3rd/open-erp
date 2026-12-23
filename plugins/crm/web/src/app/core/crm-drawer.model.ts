/** Result emitted by CRM drawers after a successful save/business action. */
export interface CrmDrawerSaved {
  /** i18n key for the success toast (translated by the list screen). */
  messageKey: string;
  /** True when the action created a new record (enables continue-create). */
  created: boolean;
  /** Drawer key to reopen for continue-create (e.g. `lead`, `account`). */
  createDrawer?: string;
  /** Id of the created/updated record when available. */
  id?: string;
  /** Optional extra message params. */
  params?: Record<string, unknown>;
  /** When true the hosting screen keeps the drawer open (in-place actions). */
  keepOpen?: boolean;
}
