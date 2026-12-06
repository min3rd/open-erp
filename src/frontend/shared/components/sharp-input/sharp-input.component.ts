import { Component, input, model } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-sharp-input',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './sharp-input.component.html',
  host: { class: 'block' }
})
export class SharpInputComponent {
  /** Explicit stable id forwarded to the single native `<input>` (preferred). */
  inputId = input<string>('');
  /** Legacy alias kept for backwards compatibility; new code must use `inputId`. */
  id = input<string>('');
  label = input<string>('');
  type = input<string>('text');
  placeholder = input<string>('');
  hint = input<string>('');
  list = input<string>('');
  error = input<string | null>(null);
  disabled = input<boolean>(false);
  required = input<boolean>(false);

  value = model<string>('');
}
