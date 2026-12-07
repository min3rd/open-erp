/**
 * Plugin-scoped i18n overlay (Sprint 19, G7 / FEAT-63).
 *
 * The PDF engine adds a handful of error/status keys. Core dictionaries live
 * under `src/frontend/web/public/i18n` and are outside the office-webapp write
 * scope, so the plugin registers the same keys through this overlay until the
 * core dictionaries include them. The source copy lives in
 * `plugins/office-webapp/web/src/i18n/{vi,en}.json`.
 */

import { Injectable } from '@angular/core';
import { I18nService, LangCode } from '@shared';

const VI: Record<string, string> = {
  'office.error.OFFICE_PDF_DECRYPT_FAILED':
    'Không thể giải mã tệp PDF. Vui lòng kiểm tra tệp hoặc thử lại.',
  'office.error.OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE':
    'Tệp PDF được mã hóa. Trình duyệt hiện chưa có bộ giải mã PDF khả dụng; vui lòng cấu hình WASM/máy chủ hoặc mở bằng ứng dụng hỗ trợ mật khẩu.',
  'office.error.OFFICE_PDF_PASSWORD_REQUIRED':
    'Tệp PDF được bảo vệ bằng mật khẩu. Nhập mật khẩu để mở tài liệu.',
  'office.error.OFFICE_PDF_INVALID_PASSWORD':
    'Mật khẩu PDF không đúng. Vui lòng thử lại.',
  'office.error.OFFICE_PDF_ENGINE_UNAVAILABLE':
    'Bộ xử lý PDF thay thế chưa được cấu hình trên máy chủ này.',
  'office.error.OFFICE_PDF_RENDER_CANCELLED':
    'Đã hủy thao tác hiển thị PDF.',
  'office.error.OFFICE_PDF_RENDER_FAILED':
    'Không thể hiển thị trang PDF này.',
  'office.pdf.password.title': 'Tài liệu được bảo vệ',
  'office.pdf.password.hint': 'Nhập mật khẩu để mở tệp PDF. Mật khẩu không được lưu lại.',
  'office.pdf.password.placeholder': 'Mật khẩu PDF',
  'office.pdf.password.submit': 'Mở khóa',
  'office.pdf.password.cancel': 'Hủy',
  'office.pdf.password.decrypting': 'Đang giải mã PDF...',
};

const EN: Record<string, string> = {
  'office.error.OFFICE_PDF_DECRYPT_FAILED':
    'Could not decrypt this PDF. Check the file or try again.',
  'office.error.OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE':
    'This PDF is encrypted. No PDF decryptor is available in the browser; configure a WASM/server engine or open the file in a password-capable app.',
  'office.error.OFFICE_PDF_PASSWORD_REQUIRED':
    'This PDF is password protected. Enter the password to open it.',
  'office.error.OFFICE_PDF_INVALID_PASSWORD':
    'The PDF password is incorrect. Please try again.',
  'office.error.OFFICE_PDF_ENGINE_UNAVAILABLE':
    'The fallback PDF engine is not configured in this deployment.',
  'office.error.OFFICE_PDF_RENDER_CANCELLED':
    'PDF rendering was cancelled.',
  'office.error.OFFICE_PDF_RENDER_FAILED':
    'This PDF page could not be rendered.',
  'office.pdf.password.title': 'Protected document',
  'office.pdf.password.hint': 'Enter the password to open this PDF. The password is never stored.',
  'office.pdf.password.placeholder': 'PDF password',
  'office.pdf.password.submit': 'Unlock',
  'office.pdf.password.cancel': 'Cancel',
  'office.pdf.password.decrypting': 'Decrypting PDF...',
};

const OVERLAYS: Partial<Record<LangCode, Record<string, string>>> = {
  [LangCode.VI]: VI,
  [LangCode.EN]: EN,
};

@Injectable()
export class OfficeI18nService extends I18nService {
  override t(code: string, params?: Record<string, any>): string {
    const text = OVERLAYS[this.currentLang()]?.[code] ?? OVERLAYS[LangCode.EN]?.[code];
    if (!text) return super.t(code, params);
    if (!params) return text;
    return text.replace(/\{(\w+)\}/g, (match, key: string) => {
      const value = params[key];
      return value === undefined || value === null ? match : String(value);
    });
  }
}
