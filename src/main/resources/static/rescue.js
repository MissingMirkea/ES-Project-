'use strict';
document.querySelectorAll('[data-auto-filter]').forEach(control => {
  control.addEventListener('change', () => control.form.requestSubmit());
});
document.querySelectorAll('[data-confirm]').forEach(form => {
  form.addEventListener('submit', event => {
    if (!window.confirm(form.dataset.confirm)) event.preventDefault();
  });
});
document.querySelectorAll('[data-unit-price]').forEach(form => {
  const count = form.elements.portions;
  const total = form.querySelector('[data-booking-total]');
  const update = () => {
    const quantity = Number(count.value);
    total.textContent = Number.isFinite(quantity) && quantity > 0
      ? (quantity * Number(form.dataset.unitPrice)).toLocaleString('ro-RO', {minimumFractionDigits:2,maximumFractionDigits:2}) + ' lei'
      : '—';
  };
  count.addEventListener('input', update);
});
document.querySelectorAll('.booking-form').forEach(form => {
  form.addEventListener('submit', () => {
    const button = form.querySelector('button[type="submit"]');
    if (button) { button.disabled = true; button.textContent = 'Se trimite…'; }
  });
});