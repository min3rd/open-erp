import { Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '../../i18n/translate.pipe';

@Component({
  selector: 'app-pagination',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './pagination.component.html'
})
export class PaginationComponent {
  /** Stable pagination id; child controls derive `<paginationId>-prev` etc. */
  paginationId = input<string>('');
  page = input<number>(0);
  size = input<number>(20);
  totalItems = input<number>(0);
  totalPages = input<number>(0);
  pageSizeOptions = input<number[]>([10, 20, 50, 100]);
  /** TASK-671: default keeps the legacy "always show the total" behaviour. */
  showTotal = input<boolean>(true);
  /** TASK-671: consumer-owned stable id forwarded to the single total <span>. */
  totalId = input<string>('');

  pageChange = output<number>();
  pageSizeChange = output<number>();

  readonly canPrev = computed(() => this.page() > 0);
  readonly canNext = computed(() => this.page() + 1 < Math.max(this.totalPages(), 1));
  readonly displayPage = computed(() => Math.min(this.page() + 1, Math.max(this.totalPages(), 1)));

  prev() {
    if (this.canPrev()) {
      this.pageChange.emit(this.page() - 1);
    }
  }

  next() {
    if (this.canNext()) {
      this.pageChange.emit(this.page() + 1);
    }
  }

  changePageSize(event: Event): void {
    const value = Number((event.target as HTMLSelectElement).value);
    if (Number.isFinite(value) && value > 0 && value !== this.size()) {
      this.pageSizeChange.emit(value);
    }
  }
}
