import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  SelectOption,
  SharpButtonComponent,
  SharpSelectComponent,
  TranslatePipe,
} from '@shared';
import { CrmOptionItem, CrmPipeline } from '../core/crm.model';

/**
 * CRM working-context chip: branch + pipeline currently selected for the
 * user/tenant, with explicit "Tất cả" (empty) selection and a forget action
 * (clears URL + remembered context).
 */
@Component({
  selector: 'app-crm-context-bar',
  standalone: true,
  imports: [CommonModule, SharpButtonComponent, SharpSelectComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './crm-context-bar.component.html',
})
export class CrmContextBarComponent {
  readonly hostId = input<string>('crm-context-bar');
  readonly branches = input<CrmOptionItem[]>([]);
  readonly pipelines = input<CrmPipeline[]>([]);
  readonly branchId = input('');
  readonly pipelineId = input('');
  readonly branchValue = input('');
  readonly pipelineValue = input('');
  readonly canUseContext = input(false);

  readonly branchChange = output<string>();
  readonly pipelineChange = output<string>();
  readonly forget = output<void>();

  readonly prefix = computed(() => this.hostId().replace(/-bar$/, '') || 'crm-context');
  readonly branchLabelId = computed(() => `${this.prefix()}-branch-label`);
  readonly branchSelectId = computed(() => `${this.prefix()}-branch-select`);
  readonly branchValueId = computed(() => `${this.prefix()}-branch-value`);
  readonly pipelineLabelId = computed(() => `${this.prefix()}-pipeline-label`);
  readonly pipelineSelectId = computed(() => `${this.prefix()}-pipeline-select`);
  readonly pipelineValueId = computed(() => `${this.prefix()}-pipeline-value`);
  readonly forgetId = computed(() => `${this.prefix()}-btn-forget`);

  readonly branchOptions = computed<SelectOption[]>(() => [
    { value: '', id: `${this.branchSelectId()}-option-all`, labelKey: 'crm.context.all' },
    ...this.branches().map((branch) => ({
      value: branch.id,
      id: `${this.branchSelectId()}-option-${branch.id}`,
      label: branch.code && branch.name ? `${branch.code} - ${branch.name}` : branch.name || branch.code,
    })),
  ]);

  readonly pipelineOptions = computed<SelectOption[]>(() => [
    { value: '', id: `${this.pipelineSelectId()}-option-all`, labelKey: 'crm.context.all' },
    ...this.pipelines().map((pipeline) => ({
      value: pipeline.id,
      id: `${this.pipelineSelectId()}-option-${pipeline.id}`,
      label: pipeline.code && pipeline.name ? `${pipeline.code} - ${pipeline.name}` : pipeline.name || pipeline.code || '',
    })),
  ]);

  readonly hasContext = computed(() => Boolean(this.branchId() || this.pipelineId()));

  onBranchSelect(value: string): void {
    this.branchChange.emit(value || '');
  }

  onPipelineSelect(value: string): void {
    this.pipelineChange.emit(value || '');
  }

  onForget(): void {
    if (this.hasContext()) {
      this.forget.emit();
    }
  }
}
