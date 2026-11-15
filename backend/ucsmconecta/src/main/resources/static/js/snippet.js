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

  // Forma de ingreso: correo o DNI
  const typeInput = form.querySelector('[data-login-type]');
  const tabs = Array.from(root.querySelectorAll('[data-tab]'));
  const userLabel = root.querySelector('[data-user-label]');
  const userErr = root.querySelector('#cl-login08-user-err');
  const MODES = {
    email: { label: 'Correo electrónico', type: 'email', inputmode: 'email', placeholder: 'usuario@ucsm.edu.pe', required: 'Por favor, ingresa tu correo electrónico.' },
    dni: { label: 'DNI', type: 'text', inputmode: 'numeric', placeholder: '12345678', required: 'Por favor, ingresa tu DNI.' }
  };
  let mode = 'email';
  const setMode = (next, focus) => {
    if (!MODES[next]) return;
    mode = next;
    const m = MODES[next];
    if (typeInput) typeInput.value = next;
    tabs.forEach((t) => t.setAttribute('aria-selected', String(t.dataset.tab === next)));
    if (userLabel) userLabel.textContent = m.label;
    if (userInput) {
      userInput.type = m.type;
      userInput.setAttribute('inputmode', m.inputmode);
      userInput.placeholder = m.placeholder;
      userInput.dataset.msg = m.required;
      if (next === 'dni') userInput.setAttribute('maxlength', '15'); else userInput.removeAttribute('maxlength');
      if (focus) userInput.focus();
    }
    // al cambiar de pestaña se limpia el error del campo
    const field = userInput && userInput.closest('[data-field]');
    if (field) { field.classList.remove('is-error'); if (userErr) userErr.textContent = ''; }
    try { localStorage.setItem('ucsm_login_type', next); } catch (err) { /* sin almacenamiento */ }
  };
  tabs.forEach((t) => t.addEventListener('click', () => { if (userInput) userInput.value = ''; setMode(t.dataset.tab, true); }));

  // Pestaña inicial: la de la URL (?type=dni), si no la última usada, si no correo
  try {
    const fromUrl = new URLSearchParams(location.search).get('type');
    const saved = localStorage.getItem('ucsm_login_type');
    setMode(MODES[fromUrl] ? fromUrl : (MODES[saved] ? saved : 'email'), false);
  } catch (err) {
    setMode('email', false);
  }

  // Cargar usuario guardado si la opción "Recuérdame" está activa
  try {
    const isRemembered = localStorage.getItem('ucsm_remember_me') === 'true';
    if (isRemembered && userInput) {
      const savedUser = localStorage.getItem('ucsm_saved_user');
      const savedType = localStorage.getItem('ucsm_saved_type');
      if (savedUser && (!savedType || savedType === mode)) userInput.value = savedUser;
      if (rememberBox) rememberBox.checked = true;
    }
  } catch (err) {
    console.warn('LocalStorage unavailable:', err);
  }

  // Validación de formato según la forma de ingreso
  const emailRegex = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
  const documentRegex = /^[a-zA-Z0-9]{6,15}$/;

  // Contrato con las apps móviles (WebView): rellenan el formulario con los datos guardados en el teléfono
  // y reciben los datos escritos al enviar (window.UcsmCreds solo existe dentro de la app).
  window.ucsmFill = (kind, identifier, password) => {
    setMode(kind === 'dni' ? 'dni' : 'email', false);
    if (userInput) userInput.value = identifier || '';
    if (pw) pw.value = password || '';
    if (rememberBox) rememberBox.checked = true;
    return true;
  };

  const messageFor = (el) => {
    const val = el.value.trim();
    if (el.required && !val) return el.dataset.msg || 'Este campo es obligatorio.';
    if (el.name === 'username' || el.name === 'user') {
      if (mode === 'dni') {
        if (!documentRegex.test(val)) return 'Ingresa tu DNI (solo letras y números, de 6 a 15 caracteres).';
      } else if (!emailRegex.test(val)) {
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

    // Dentro de la app móvil: entrega los datos para guardarlos cifrados en el teléfono (solo se guardan si el login resulta correcto)
    try {
      if (window.UcsmCreds && typeof window.UcsmCreds.capture === 'function') {
        window.UcsmCreds.capture(mode, userInput.value.trim(), pw.value);
      }
    } catch (err) { /* la app no está disponible: se ignora */ }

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
        localStorage.setItem('ucsm_saved_type', mode);
      } else {
        localStorage.removeItem('ucsm_remember_me');
        localStorage.removeItem('ucsm_saved_user');
        localStorage.removeItem('ucsm_saved_type');
      }
      // Limpiar cualquier residuo previo de contraseña si existió
      localStorage.removeItem('ucsm_saved_pw');
    } catch (err) {
      console.warn('Could not update LocalStorage:', err);
    }
  });
})();




