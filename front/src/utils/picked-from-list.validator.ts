import { AbstractControl, ValidationErrors } from '@angular/forms';

/** An autocomplete field holds the object picked in its list, or the text typed so far: text alone names nothing. */
export function pickedFromList(control: AbstractControl): ValidationErrors | null {
  return typeof control.value === 'string' && control.value.trim() !== '' ? { notPicked: true } : null;
}
