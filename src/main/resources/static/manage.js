'use strict';
let session;
const notice = document.querySelector('#notice');
const productForm = document.querySelector('#product-form');
const offerForm = document.querySelector('#offer-form');
const rescueForm = document.querySelector('#rescue-form');
const isAdmin = document.querySelector('#management').dataset.admin === 'true';
function report(message, failed = false) {
  notice.textContent = message;
  notice.className = failed ? 'error' : 'success';
}
async function request(path, options = {}) {
  const headers = { ...options.headers };
  if (session && options.method && options.method !== 'GET') headers[session.csrfHeader] = session.csrfToken;
  const response = await fetch(path, { ...options, headers });
  const result = response.status === 204 ? null : await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(result.detail || (result.errors ? result.errors.join(', ') : 'Cererea a eșuat: ' + response.status));
  return result;
}
function resetEditor() {
  if (!productForm) return;
  productForm.reset();
  productForm.elements.id.value = '';
  document.querySelector('#editor-title').textContent = 'Adaugă un produs';
}
function option(select, value, label) {
  const element = document.createElement('option');
  element.value = value; element.textContent = label; select.append(element);
}
async function loadProducts() {
  const products = await request('/api/products');
  const body = document.querySelector('#products');
  body.replaceChildren(); offerForm.elements.productId.replaceChildren(); rescueForm.elements.productId.replaceChildren();
  products.forEach(product => {
    option(offerForm.elements.productId, product.id, product.name); option(rescueForm.elements.productId, product.id, product.name);
    const row = document.createElement('tr');
    [product.id, product.name, product.category, [product.proteinPer100g, product.fatPer100g, product.carbsPer100g].join(' / ')].forEach(value => {
      const cell = document.createElement('td'); cell.textContent = value; row.append(cell);
    });
    const actions = document.createElement('td');
    if (isAdmin) {
      const edit = document.createElement('button'); edit.textContent = 'Editează';
      edit.addEventListener('click', () => {
        Object.keys(product).forEach(key => { if (productForm.elements[key]) productForm.elements[key].value = product[key]; });
        document.querySelector('#editor-title').textContent = 'Editează: ' + product.name;
        productForm.scrollIntoView({ behavior: 'smooth' });
      });
      const remove = document.createElement('button'); remove.textContent = 'Șterge';
      remove.addEventListener('click', async () => {
        if (!window.confirm('Ștergi produsul „' + product.name + '”?')) return;
        try {
          await request('/api/products/' + product.id, { method: 'DELETE' });
          resetEditor(); await loadProducts(); report('Produs șters.');
        } catch (error) { report(error.message, true); }
      });
      actions.append(edit, remove);
    } else actions.textContent = 'Doar administratorul poate modifica';
    row.append(actions); body.append(row);
  });
}
productForm?.addEventListener('submit', async event => {
  event.preventDefault();
  const values = Object.fromEntries(new FormData(productForm)); const id = values.id; delete values.id;
  Object.keys(values).forEach(key => { if (!['name', 'category'].includes(key)) values[key] = Number(values[key]); });
  try {
    await request('/api/products' + (id ? '/' + id : ''), { method: id ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(values) });
    resetEditor(); await loadProducts(); report(id ? 'Produs actualizat.' : 'Produs creat.');
  } catch (error) { report(error.message, true); }
});
document.querySelector('#cancel-edit')?.addEventListener('click', resetEditor);
offerForm.addEventListener('submit', async event => {
  event.preventDefault();
  try {
    await request('/api/offers?' + new URLSearchParams(new FormData(offerForm)), { method: 'POST' });
    report('Oferta a fost publicată. O poți vedea în magazin.');
  } catch (error) { report(error.message, true); }
});
document.querySelectorAll('[data-demo]').forEach(button => button.addEventListener('click', async () => {
  try { document.querySelector('#demo-output').textContent = JSON.stringify(await request(button.dataset.demo), null, 2); }
  catch (error) { report(error.message, true); }
}));
async function initialize() {
  try {
    session = await request('/api/session');
    document.querySelector('#identity').textContent = session.username + ' · ' + session.roles.map(role => role.authority.replace('ROLE_', '')).join(', ');
    const stores = await request('/api/stores');
    stores.forEach(store => { option(offerForm.elements.storeId, store.id, store.name); option(rescueForm.elements.storeId, store.id, store.name); });
    await loadProducts();
  } catch (error) { report(error.message, true); }
}
function setPickupDefaults() {
  const localValue = date => new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  rescueForm.elements.pickupStart.value = localValue(new Date(Date.now() + 3600000));
  rescueForm.elements.pickupEnd.value = localValue(new Date(Date.now() + 10800000));
}
rescueForm.addEventListener('submit', async event => {
  event.preventDefault();
  const values = Object.fromEntries(new FormData(rescueForm));
  ['storeId','productId','portions','discountedPrice','originalPrice'].forEach(key => { values[key] = Number(values[key]); });
  const button = rescueForm.querySelector('button');
  button.disabled = true;
  try {
    await request('/api/rescue/offers', {method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify(values)});
    rescueForm.reset(); setPickupDefaults();
    report('Pachetul a fost publicat și este disponibil în Descoperă.');
    notice.scrollIntoView({behavior:'smooth', block:'center'});
  } catch (error) { report(error.message, true); }
  finally { button.disabled = false; }
});
setPickupDefaults();
initialize();