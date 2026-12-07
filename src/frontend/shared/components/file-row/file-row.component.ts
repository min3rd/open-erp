import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { Observable, take } from 'rxjs';
import { PluginHostService } from '../../plugin-host/plugin-host.service';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { buildOfficeOpenUrl, isOfficeFileName, openOfficeTarget } from '../../office/office-open';
import { IconComponent } from '../icon/icon.component';

/**
 * Shared file row: renders a file name/meta plus icon-only actions and owns the
 * "open in Office" decision. When the tenant has the Office plugin active (and
 * the extension is supported) the open action goes to the Office editor in a new
 * tab; otherwise it falls back to download or a plain file tab.
 *
 * Plugins only supply the file identity (name + id/url or a lazy signed-URL
 * resolver) and never ship their own Office button:
 *
 *   <app-file-row [fileName]="doc.file_name" [resolveUrl]="resolver(doc)" />
 */
@Component({
  selector: 'app-file-row',
  standalone: true,
  imports: [IconComponent, TranslatePipe],
  templateUrl: './file-row.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FileRowComponent {
  /** Stable id prefix for the row and its open/download buttons. */
  hostId = input<string>('');
  private pluginHost = inject(PluginHostService);

  constructor() {
    // The host normally preloads the manifest; a plugin mounted standalone
    // still needs the screen list before it can decide to show the action.
    if (!this.pluginHost.manifest()) {
      void this.pluginHost.loadManifest();
    }
  }

  /** Display name including the extension (used for the Office decision). */
  fileName = input.required<string>();
  /** Secondary line: document type, version, size, ... */
  meta = input<string>('');
  /** Existing same-origin file URL (signed download links are fine). */
  fileUrl = input<string | null>(null);
  /** Office ERP document id for a `?docId` deep link. */
  docId = input<string | null>(null);
  /** Optional Office document version for the deep link. */
  version = input<number | null>(null);
  /** Direct download URL; when absent the parent handles `downloadRequested`. */
  downloadUrl = input<string | null>(null);
  /**
   * Lazily resolves a signed URL after the click (keeps the popup gesture).
   * Return an absolute or same-API relative URL.
   */
  resolveUrl = input<(() => Observable<string>) | null>(null);
  /** Shows the download action. Bind `downloadRequested` when no URL is given. */
  showDownload = input<boolean>(false);

  downloadRequested = output<void>();

  /** Office is only offered when the tenant actually has the screen mounted. */
  readonly officeAvailable = computed(() =>
    this.pluginHost.screens().some((screen) => screen.plugin_key === 'office-webapp')
  );

  readonly canOpenInOffice = computed(() =>
    this.officeAvailable()
    && isOfficeFileName(this.fileName())
    && Boolean(this.docId() || this.fileUrl() || this.resolveUrl())
  );

  readonly hasFile = computed(() => Boolean(this.fileUrl() || this.downloadUrl() || this.resolveUrl()));

  openFile(): void {
    if (!this.canOpenInOffice()) {
      this.download();
      return;
    }
    const resolver = this.resolveUrl();
    if (resolver) {
      // Open the tab synchronously so the browser keeps the user gesture; the
      // signed URL is resolved afterwards and then navigates that tab.
      const tab = window.open('about:blank', '_blank');
      try { if (tab) tab.opener = null; } catch { /* cross-origin */ }
      resolver().pipe(take(1)).subscribe({
        next: (url) => {
          const href = url ? buildOfficeOpenUrl({ fileUrl: url, fileName: this.fileName() }) : null;
          if (!href || !tab) {
            tab?.close();
            return;
          }
          try { tab.location.replace(href); } catch { tab.close(); }
        },
        error: () => tab?.close(),
      });
      return;
    }
    const opened = openOfficeTarget({
      docId: this.docId() ?? undefined,
      version: this.version() ?? undefined,
      fileUrl: this.fileUrl() ?? undefined,
      fileName: this.fileName(),
    });
    if (!opened) {
      this.download();
    }
  }

  download(): void {
    const url = this.downloadUrl() ?? this.fileUrl();
    if (!url) {
      this.downloadRequested.emit();
      return;
    }
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = this.fileName();
    anchor.rel = 'noopener';
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
  }
}
