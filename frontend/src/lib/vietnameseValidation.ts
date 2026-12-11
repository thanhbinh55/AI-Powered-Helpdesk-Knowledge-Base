import type { FormEvent } from 'react';

type Field = HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement;

function isField(target: EventTarget): target is Field {
  return target instanceof HTMLInputElement || target instanceof HTMLSelectElement || target instanceof HTMLTextAreaElement;
}

export const vietnameseValidation = {
  onInvalid(event: FormEvent<HTMLFormElement>) {
    const field = event.target;
    if (!isField(field)) return;
    const validity = field.validity;
    if (validity.valueMissing) {
      field.setCustomValidity(field instanceof HTMLSelectElement ? 'Vui lòng chọn một mục.' : 'Vui lòng điền vào trường này.');
    } else if (field instanceof HTMLInputElement && field.type === 'email' && validity.typeMismatch) {
      field.setCustomValidity('Vui lòng nhập địa chỉ email hợp lệ.');
    } else if (!(field instanceof HTMLSelectElement) && validity.tooShort) {
      field.setCustomValidity(`Vui lòng nhập ít nhất ${field.minLength} ký tự.`);
    }
  },
  onInput(event: FormEvent<HTMLFormElement>) {
    if (isField(event.target)) event.target.setCustomValidity('');
  },
};
