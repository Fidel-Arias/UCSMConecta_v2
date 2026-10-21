/*!
 * login-page-08 - Colorlib. No jQuery, no framework.
 * Behaviours: own-script
 */
/* The page's own script, translated to Spanish for UCSM Conecta. */
(() => {
  'use strict';

  const root = document.querySelector('.cl-login08');
  if (!root) return;
  const view = root.querySelector('[data-view]');
  const form = root.querySelector('[data-form]');
  const live = root.querySelector('[data-live]');
  const caps = root.querySelector('[data-caps]');
  const pw = form && form.elements.password;
  const userInput = form && (form.elements.username || form.elements.user);
  const rememberBox = form && form.elements.remember;
  const toggle = root.querySelector('[data-pw-toggle]');
  if (!form || !pw) return;

  // Cargar correo guardado si la opción "Recuérdame" está activa
  try {
    const isRemembered = localStorage.getItem('ucsm_remember_me') === 'true';
    if (isRemembered && userInput) {
      const savedUser = localStorage.getItem('ucsm_saved_user');
      if (savedUser) userInput.value = savedUser;
      if (rememberBox) rememberBox.checked = true;
    }
  } catch (err) {
    console.warn('LocalStorage unavailable:', err);
  }

  // Regex para validación de formato de correo electrónico
  const emailRegex = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;

  const messageFor = (el) => {
    const val = el.value.trim();
    if (el.required && !val) return el.dataset.msg || 'Este campo es obligatorio.';
    if (el.type === 'email' || el.name === 'username' || el.name === 'user') {
      if (!emailRegex.test(val)) {
        return 'Ingresa un correo electrónico válido (ejemplo: usuario@ucsm.edu.pe).';
      }
    }
    if (el.minLength > 0 && el.value.length < el.minLength) {
      return `La contraseña debe tener al menos ${el.minLength} caracteres.`;
    }
    return '';
  };
  const check = (field) => {
    const el = field.querySelector('input');
    const msg = messageFor(el);
    field.querySelector('[data-error]').textContent = msg;
    field.classList.toggle('is-error', !!msg);
    if (msg) el.setAttribute('aria-invalid', 'true'); else el.removeAttribute('aria-invalid');
    return !msg;
  };
  const fields = Array.from(form.querySelectorAll('[data-field]'));
  fields.forEach((field) => {
    field.addEventListener('focusout', (e) => {
      if (field.contains(e.relatedTarget) || (e.relatedTarget && e.relatedTarget.matches('button')) || !field.querySelector('input').value) return;
      field.dataset.touched = '1';
      check(field);
    });
    field.addEventListener('input', () => { if (field.dataset.touched) check(field); });
  });

  const shy = () => root.classList.toggle('is-shy', document.activeElement === pw && pw.type === 'password');
  pw.addEventListener('focus', shy);
  pw.addEventListener('blur', () => { root.classList.remove('is-shy'); if (caps) caps.hidden = true; });

  if (toggle) {
    toggle.addEventListener('click', () => {
      const show = pw.type === 'password';
      pw.type = show ? 'text' : 'password';
      toggle.setAttribute('aria-pressed', String(show));
      shy();
    });
  }

  let capsOn = false;
  const capsCheck = (e) => {
    if (typeof e.getModifierState !== 'function' || !caps) return;
    const on = e.getModifierState('CapsLock');
    caps.hidden = !on;
    if (on !== capsOn) {
      capsOn = on;
      if (live) live.textContent = on ? 'Bloq Mayús está activado.' : '';
    }
  };
  pw.addEventListener('keydown', capsCheck);
  pw.addEventListener('keyup', capsCheck);

  const submitBtn = form.querySelector('.cl-login08__submit');
  let isSubmitting = false;

  if (submitBtn) {
    submitBtn.addEventListener('click', (e) => {
      if (isSubmitting) {
        e.preventDefault();
        e.stopImmediatePropagation();
        return false;
      }
    });
  }

  form.addEventListener('submit', (e) => {
    if (isSubmitting) {
      e.preventDefault();
      return false;
    }

    fields.forEach((f) => { f.dataset.touched = '1'; });
    const bad = fields.filter((f) => !check(f));
    if (bad.length) {
      e.preventDefault();
      if (live) live.textContent = `Por favor, completa los campos requeridos: ${bad.map((f) => f.querySelector('[data-error]').textContent).join(' ')}`;
      bad[0].querySelector('input').focus();
      return;
    }

    // Idempotencia: Bloquear inmediatamente cualquier segundo clic o reenvío
    isSubmitting = true;
    if (submitBtn) {
      submitBtn.style.pointerEvents = 'none';
      submitBtn.style.opacity = '0.7';
      submitBtn.setAttribute('aria-busy', 'true');
      submitBtn.innerHTML = 'Iniciando sesión... <span aria-hidden="true">⏳</span>';
      setTimeout(() => {
        submitBtn.disabled = true;
      }, 0);
    }

    // Por seguridad (OWASP), en LocalStorage SOLO se almacena el correo del usuario, NUNCA la contraseña en texto plano.
    try {
      if (rememberBox && rememberBox.checked && userInput) {
        localStorage.setItem('ucsm_remember_me', 'true');
        localStorage.setItem('ucsm_saved_user', userInput.value.trim());
      } else {
        localStorage.removeItem('ucsm_remember_me');
        localStorage.removeItem('ucsm_saved_user');
      }
      // Limpiar cualquier residuo previo de contraseña si existió
      localStorage.removeItem('ucsm_saved_pw');
    } catch (err) {
      console.warn('Could not update LocalStorage:', err);
    }
  });
})();




