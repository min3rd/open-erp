import { Component, input, model } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '../../i18n/translate.pipe';
import { SelectOption } from '../../models/ui.model';

@Component({
  selector: 'app-sharp-select',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  templateUrl: './sharp-select.component.html',
  host: { class: 'block' }
})
export class SharpSelectComponent {
  /** Explicit stable id forwarded to the single native `<select>` (preferred). */
  inputId = input<string>('');
  /** Legacy alias kept for backwards compatibility; new code must use `inputId`. */
  id = input<string>('');
  label = input<string>('');
  options = input<SelectOption[]>([]);
  hint = input<string>('');
  error = input<string | null>(null);
  disabled = input<boolean>(false);
  required = input<boolean>(false);

  value = model<string>('');
}
