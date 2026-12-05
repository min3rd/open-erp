import { Injectable } from '@angular/core';

export type OfficeDraftApp = 'word' | 'excel' | 'ppt' | 'pdf';

export interface OfficeDraftRecord {
  /** Stable local key: ERP document id when present, otherwise the file name. */
  id: string;
  fileName: string;
  app: OfficeDraftApp;
  updatedAt: number;
  bytes: ArrayBuffer;
  erpDocId?: string | null;
}

@Injectable({ providedIn: 'root' })
export class OfficeDraftService {
  private dbPromise: Promise<IDBDatabase> | null = null;

  private open(): Promise<IDBDatabase> {
    if (this.dbPromise) return this.dbPromise;
    this.dbPromise = new Promise((resolve, reject) => {
      if (typeof indexedDB === 'undefined') {
        reject(new Error('INDEXEDDB_UNAVAILABLE'));
        return;
      }
      const request = indexedDB.open('open_erp_office_drafts', 1);
      request.onupgradeneeded = () => {
        const db = request.result;
        if (!db.objectStoreNames.contains('drafts')) {
          const store = db.createObjectStore('drafts', { keyPath: 'id' });
          store.createIndex('updatedAt', 'updatedAt');
        }
      };
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error ?? new Error('INDEXEDDB_OPEN_FAILED'));
    });
    return this.dbPromise;
  }

  async put(record: OfficeDraftRecord): Promise<void> {
    const db = await this.open();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction('drafts', 'readwrite');
      tx.objectStore('drafts').put(record);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error ?? new Error('INDEXEDDB_PUT_FAILED'));
      tx.onabort = () => reject(tx.error ?? new Error('INDEXEDDB_PUT_ABORTED'));
    });
  }

  async list(): Promise<OfficeDraftRecord[]> {
    const db = await this.open();
    return new Promise((resolve, reject) => {
      const tx = db.transaction('drafts', 'readonly');
      const request = tx.objectStore('drafts').getAll();
      request.onsuccess = () => {
        const rows = (request.result as OfficeDraftRecord[]).slice();
        rows.sort((a, b) => b.updatedAt - a.updatedAt);
        resolve(rows);
      };
      request.onerror = () => reject(request.error ?? new Error('INDEXEDDB_LIST_FAILED'));
    });
  }

  async get(id: string): Promise<OfficeDraftRecord | null> {
    const db = await this.open();
    return new Promise((resolve, reject) => {
      const tx = db.transaction('drafts', 'readonly');
      const request = tx.objectStore('drafts').get(id);
      request.onsuccess = () => resolve((request.result as OfficeDraftRecord | undefined) ?? null);
      request.onerror = () => reject(request.error ?? new Error('INDEXEDDB_GET_FAILED'));
    });
  }

  async delete(id: string): Promise<void> {
    const db = await this.open();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction('drafts', 'readwrite');
      tx.objectStore('drafts').delete(id);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error ?? new Error('INDEXEDDB_DELETE_FAILED'));
      tx.onabort = () => reject(tx.error ?? new Error('INDEXEDDB_DELETE_ABORTED'));
    });
  }

  async clear(): Promise<void> {
    const db = await this.open();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction('drafts', 'readwrite');
      tx.objectStore('drafts').clear();
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error ?? new Error('INDEXEDDB_CLEAR_FAILED'));
      tx.onabort = () => reject(tx.error ?? new Error('INDEXEDDB_CLEAR_ABORTED'));
    });
  }
}
