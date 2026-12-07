import { Component, input, model } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-sharp-textarea',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './sharp-textarea.component.html',
  host: { class: 'block' }
})
export class SharpTextareaComponent {
  /** Explicit stable id forwarded to the single native `<textarea>` (preferred). */
  inputId = input<string>('');
  /** Legacy alias kept for backwards compatibility; new code must use `inputId`. */
  id = input<string>('');
  label = input<string>('');
  placeholder = input<string>('');
  rows = input<number>(3);
  maxlength = input<number | null>(null);
  error = input<string | null>(null);
  disabled = input<boolean>(false);
  required = input<boolean>(false);

  value = model<string>('');
}
