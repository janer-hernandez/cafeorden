/**
 * Controlador principal del Cliente Web de CaféOrden (HTML5 + CSS3 + JS Vanilla).
 * Implementa RF-01 (Catálogo), RF-03 (Pedidos <= 3 interacciones), RF-05 (Seguimiento + Polling)
 * y RNF-02 (Tolerancia a fallos sin congelar la interfaz).
 */

import { crearPedido, fetchPedidos, fetchProductos } from "./api.js";

const POLLING_INTERVAL_MS = 6000;
const ESTADOS_ORDEN = ["PENDIENTE", "EN_PREPARACION", "LISTO", "ENTREGADO"];
const ESTADO_LABELS = {
  PENDIENTE: "Pendiente",
  EN_PREPARACION: "En preparación",
  LISTO: "Listo",
  ENTREGADO: "Entregado",
};

const state = {
  allProductos: [],
  filteredProductos: [],
  selectedCategoria: "",
  onlyAvailable: false,
  cart: new Map(), // producto_id -> { producto, cantidad }
  trackedCode: "",
  submitting: false,
  pollingTimer: null,
};

const dom = {
  connectionDot: document.getElementById("connection-dot"),
  connectionLabel: document.getElementById("connection-label"),
  btnRefreshAll: document.getElementById("btn-refresh-all"),
  alertContainer: document.getElementById("alert-container"),
  filterOnlyAvailable: document.getElementById("filter-only-available"),
  categoryPills: document.getElementById("category-pills"),
  catalogGrid: document.getElementById("catalog-grid"),
  cartCountBadge: document.getElementById("cart-count-badge"),
  cartItems: document.getElementById("cart-items"),
  cartTotal: document.getElementById("cart-total"),
  orderForm: document.getElementById("order-form"),
  clienteNombre: document.getElementById("cliente-nombre"),
  pedidoNotas: document.getElementById("pedido-notas"),
  btnSubmitOrder: document.getElementById("btn-submit-order"),
  btnClearCart: document.getElementById("btn-clear-cart"),
  orderConfirmation: document.getElementById("order-confirmation"),
  confirmedCode: document.getElementById("confirmed-code"),
  confirmedDetails: document.getElementById("confirmed-details"),
  pollingIntervalLabel: document.getElementById("polling-interval-label"),
  lastPollTime: document.getElementById("last-poll-time"),
  trackingForm: document.getElementById("tracking-form"),
  trackingCodeInput: document.getElementById("tracking-code-input"),
  trackedOrderCard: document.getElementById("tracked-order-card"),
  boardPrep: document.getElementById("board-prep"),
  boardReady: document.getElementById("board-ready"),
  countPrep: document.getElementById("count-prep"),
  countReady: document.getElementById("count-ready"),
};

const currencyFormatter = new Intl.NumberFormat("es-CO", {
  style: "currency",
  currency: "COP",
  maximumFractionDigits: 0,
});

function formatPrice(value) {
  return currencyFormatter.format(Number(value) || 0);
}

function escapeHtml(text) {
  return String(text ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function setConnectionStatus(ok, message) {
  dom.connectionDot.className = `status-dot ${ok ? "status-dot--ok" : "status-dot--error"}`;
  dom.connectionLabel.textContent = message;
}

function showAlert(message, type = "error", autoDismissMs = 7000) {
  const alertEl = document.createElement("div");
  alertEl.className = `alert alert--${type}`;

  const textSpan = document.createElement("span");
  textSpan.textContent = message;

  const closeBtn = document.createElement("button");
  closeBtn.type = "button";
  closeBtn.className = "alert__close";
  closeBtn.setAttribute("aria-label", "Cerrar alerta");
  closeBtn.textContent = "×";
  closeBtn.addEventListener("click", () => alertEl.remove());

  alertEl.append(textSpan, closeBtn);
  dom.alertContainer.replaceChildren(alertEl);

  if (autoDismissMs > 0) {
    window.setTimeout(() => {
      if (alertEl.isConnected) {
        alertEl.remove();
      }
    }, autoDismissMs);
  }
}

/* ==================== CATÁLOGO (RF-01) ==================== */

function renderCategoryPills(productos) {
  const categories = [...new Set(productos.map((p) => p.categoria))].sort();
  dom.categoryPills.innerHTML = "";

  const allPill = createCategoryPill("Todas", "");
  dom.categoryPills.appendChild(allPill);

  for (const cat of categories) {
    dom.categoryPills.appendChild(createCategoryPill(cat, cat));
  }
}

function createCategoryPill(label, value) {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.role = "tab";
  const isActive = state.selectedCategoria === value;
  btn.className = `pill ${isActive ? "pill--active" : ""}`;
  btn.setAttribute("aria-selected", String(isActive));
  btn.dataset.categoria = value;
  btn.textContent = label;
  btn.addEventListener("click", async () => {
    state.selectedCategoria = value;
    renderCategoryPills(state.allProductos);
    await loadCatalog({ silentErrors: false });
  });
  return btn;
}

function renderCatalog(productos) {
  if (!productos.length) {
    dom.catalogGrid.innerHTML =
      '<div class="empty-state">No hay productos que coincidan con los filtros seleccionados.</div>';
    return;
  }

  dom.catalogGrid.innerHTML = "";
  for (const producto of productos) {
    const card = document.createElement("article");
    card.className = `product-card ${producto.disponible ? "" : "product-card--disabled"}`;

    const badgeClass = producto.disponible ? "badge--available" : "badge--soldout";
    const badgeText = producto.disponible ? "Disponible" : "Agotado";
    const inCart = state.cart.get(producto.id)?.cantidad || 0;

    card.innerHTML = `
      <div>
        <div class="product-card__meta">
          <span class="product-card__category">${escapeHtml(producto.categoria)}</span>
          <span class="badge ${badgeClass}">${badgeText}</span>
        </div>
        <h3 class="product-card__name">${escapeHtml(producto.nombre)}</h3>
        <p class="product-card__desc">${escapeHtml(producto.descripcion || "")}</p>
      </div>
      <div class="product-card__footer">
        <span class="product-card__price">${formatPrice(producto.precio_unitario)}</span>
        <button
          type="button"
          class="btn ${producto.disponible ? "btn--primary" : "btn--ghost"} btn--sm"
          data-add-id="${producto.id}"
          ${producto.disponible ? "" : "disabled"}
        >
          ${producto.disponible ? (inCart > 0 ? `+ Agregar (${inCart})` : "+ Agregar") : "Agotado"}
        </button>
      </div>
    `;

    const addBtn = card.querySelector("[data-add-id]");
    if (producto.disponible && addBtn) {
      addBtn.addEventListener("click", () => addToCart(producto));
    }

    dom.catalogGrid.appendChild(card);
  }
}

async function loadCatalog({ silentErrors = false } = {}) {
  try {
    // Cargamos primero todo el catálogo para mantener categorías completas y sincronizar carrito
    const all = await fetchProductos();
    state.allProductos = all;
    syncCartWithCatalog(all);
    renderCategoryPills(all);

    const filtered = await fetchProductos({
      categoria: state.selectedCategoria,
      disponible: state.onlyAvailable ? true : null,
    });
    state.filteredProductos = filtered;
    renderCatalog(filtered);
    setConnectionStatus(true, "API conectada");
  } catch (error) {
    setConnectionStatus(false, "API sin conexión");
    if (!silentErrors) {
      showAlert(error.message, "error");
    }
    if (!state.allProductos.length) {
      dom.catalogGrid.innerHTML =
        '<div class="empty-state">No se pudo cargar el catálogo. Usa "Actualizar" cuando el servidor esté disponible.</div>';
    }
  }
}

/* ==================== CARRITO Y PEDIDOS (RF-03) ==================== */

function syncCartWithCatalog(productos) {
  const byId = new Map(productos.map((p) => [p.id, p]));
  let removedSoldOut = false;

  for (const [id, entry] of state.cart.entries()) {
    const latest = byId.get(id);
    if (!latest || !latest.disponible) {
      state.cart.delete(id);
      removedSoldOut = true;
    } else {
      entry.producto = latest;
    }
  }

  if (removedSoldOut) {
    showAlert("Se retiró del carrito un producto que pasó a estado agotado.", "info");
  }
  renderCart();
}

function addToCart(producto) {
  if (!producto.disponible) {
    return;
  }
  const existing = state.cart.get(producto.id);
  if (existing) {
    existing.cantidad += 1;
  } else {
    state.cart.set(producto.id, { producto, cantidad: 1 });
  }
  renderCart();
  renderCatalog(state.filteredProductos);
}

function updateCartQuantity(productoId, delta) {
  const entry = state.cart.get(productoId);
  if (!entry) {
    return;
  }
  entry.cantidad += delta;
  if (entry.cantidad <= 0) {
    state.cart.delete(productoId);
  }
  renderCart();
  renderCatalog(state.filteredProductos);
}

function clearCart() {
  state.cart.clear();
  renderCart();
  renderCatalog(state.filteredProductos);
}

function renderCart() {
  const entries = [...state.cart.values()];
  const totalItems = entries.reduce((acc, item) => acc + item.cantidad, 0);
  const totalAmount = entries.reduce(
    (acc, item) => acc + item.producto.precio_unitario * item.cantidad,
    0,
  );

  dom.cartCountBadge.textContent = `${totalItems} ${totalItems === 1 ? "ítem" : "ítems"}`;
  dom.cartTotal.textContent = formatPrice(totalAmount);

  dom.btnSubmitOrder.disabled = entries.length === 0 || state.submitting;
  dom.btnClearCart.disabled = entries.length === 0 || state.submitting;

  if (!entries.length) {
    dom.cartItems.innerHTML =
      '<div class="empty-state empty-state--compact">Agrega productos del catálogo para iniciar tu pedido.</div>';
    return;
  }

  dom.cartItems.innerHTML = "";
  for (const { producto, cantidad } of entries) {
    const subtotal = producto.precio_unitario * cantidad;
    const row = document.createElement("div");
    row.className = "cart-item";
    row.innerHTML = `
      <div>
        <div class="cart-item__name">${escapeHtml(producto.nombre)}</div>
        <div class="cart-item__unit">${formatPrice(producto.precio_unitario)} c/u</div>
      </div>
      <div class="cart-item__controls">
        <button type="button" class="qty-btn" data-dec="${producto.id}" aria-label="Disminuir cantidad">−</button>
        <strong>${cantidad}</strong>
        <button type="button" class="qty-btn" data-inc="${producto.id}" aria-label="Aumentar cantidad">+</button>
        <span class="cart-item__subtotal">${formatPrice(subtotal)}</span>
      </div>
    `;
    row.querySelector("[data-dec]").addEventListener("click", () => updateCartQuantity(producto.id, -1));
    row.querySelector("[data-inc]").addEventListener("click", () => updateCartQuantity(producto.id, 1));
    dom.cartItems.appendChild(row);
  }
}

async function handleOrderSubmit(event) {
  event.preventDefault();
  if (state.submitting) {
    return;
  }

  const entries = [...state.cart.values()];
  if (!entries.length) {
    showAlert("Agrega al menos un producto antes de confirmar el pedido.", "info");
    return;
  }

  const clienteNombre = dom.clienteNombre.value.trim();
  if (!clienteNombre) {
    showAlert("Ingresa el nombre del cliente para registrar el pedido.", "error");
    dom.clienteNombre.focus();
    return;
  }

  const notas = dom.pedidoNotas.value.trim();
  const payload = {
    cliente_nombre: clienteNombre,
    notas: notas || null,
    items: entries.map(({ producto, cantidad }) => ({
      producto_id: producto.id,
      cantidad,
    })),
  };

  state.submitting = true;
  dom.btnSubmitOrder.disabled = true;
  dom.btnSubmitOrder.textContent = "Enviando pedido...";

  try {
    const created = await crearPedido(payload);
    dom.confirmedCode.textContent = created.codigo;
    dom.confirmedDetails.textContent =
      `Cliente: ${created.cliente_nombre} · Total: ${formatPrice(created.total)} · Estado: ${ESTADO_LABELS[created.estado] || created.estado}`;
    dom.orderConfirmation.classList.remove("hidden");

    dom.pedidoNotas.value = "";
    clearCart();

    // Pre-cargar el código recién generado en la sección de seguimiento
    state.trackedCode = created.codigo;
    dom.trackingCodeInput.value = created.codigo;
    renderTrackedOrder(created);
    showAlert(`Pedido ${created.codigo} creado exitosamente.`, "success", 5000);

    await pollOrders({ silentErrors: true });
  } catch (error) {
    showAlert(error.message, "error");
    // Si un producto se agotó justo antes, refrescamos catálogo automáticamente
    await loadCatalog({ silentErrors: true });
  } finally {
    state.submitting = false;
    dom.btnSubmitOrder.textContent = "Confirmar Pedido";
    renderCart();
  }
}

/* ==================== SEGUIMIENTO Y TABLERO (RF-05) ==================== */

function renderTrackedOrder(pedido) {
  if (!pedido) {
    dom.trackedOrderCard.classList.add("hidden");
    dom.trackedOrderCard.innerHTML = "";
    return;
  }

  const currentIdx = ESTADOS_ORDEN.indexOf(pedido.estado);
  const stepsHtml = ESTADOS_ORDEN.map((estado, idx) => {
    let cls = "step";
    if (idx < currentIdx) cls += " step--done";
    if (idx === currentIdx) cls += " step--current";
    return `<div class="${cls}">${idx + 1}. ${ESTADO_LABELS[estado]}</div>`;
  }).join("");

  const itemsSummary = pedido.items
    .map((item) => `${item.cantidad}× ${escapeHtml(item.producto_nombre)} (${formatPrice(item.subtotal)})`)
    .join(" · ");

  dom.trackedOrderCard.innerHTML = `
    <div class="tracked-order__header">
      <div>
        <span class="tracked-order__code">${escapeHtml(pedido.codigo)}</span>
        <span class="badge badge--warm">${escapeHtml(pedido.cliente_nombre)}</span>
      </div>
      <strong>Total: ${formatPrice(pedido.total)}</strong>
    </div>
    <div class="stepper" aria-label="Progreso del pedido">${stepsHtml}</div>
    <p class="panel__hint"><strong>Detalle:</strong> ${itemsSummary}</p>
  `;
  dom.trackedOrderCard.classList.remove("hidden");
}

function renderTurnBoard(pedidos) {
  const inPrep = pedidos.filter((p) => p.estado === "EN_PREPARACION");
  const ready = pedidos.filter((p) => p.estado === "LISTO");

  dom.countPrep.textContent = String(inPrep.length);
  dom.countReady.textContent = String(ready.length);

  renderBoardColumn(dom.boardPrep, inPrep, "Sin pedidos en preparación.");
  renderBoardColumn(dom.boardReady, ready, "Sin pedidos listos por ahora.");
}

function renderBoardColumn(container, list, emptyText) {
  if (!list.length) {
    container.innerHTML = `<div class="empty-state empty-state--compact">${escapeHtml(emptyText)}</div>`;
    return;
  }

  container.innerHTML = "";
  for (const pedido of list) {
    const ticket = document.createElement("div");
    ticket.className = "turn-ticket";
    ticket.innerHTML = `
      <div class="turn-ticket__code">${escapeHtml(pedido.codigo)}</div>
      <div class="turn-ticket__client">${escapeHtml(pedido.cliente_nombre)}</div>
    `;
    container.appendChild(ticket);
  }
}

async function handleTrackingSearch(event) {
  event.preventDefault();
  const code = dom.trackingCodeInput.value.trim().toUpperCase();
  if (!code) {
    state.trackedCode = "";
    renderTrackedOrder(null);
    return;
  }

  state.trackedCode = code;
  try {
    const matches = await fetchPedidos({ codigo: code });
    if (!matches.length) {
      renderTrackedOrder(null);
      showAlert(`No se encontró ningún pedido con el código "${code}".`, "info");
      return;
    }
    renderTrackedOrder(matches[0]);
  } catch (error) {
    showAlert(error.message, "error");
  }
}

async function pollOrders({ silentErrors = true } = {}) {
  try {
    const pedidos = await fetchPedidos();
    renderTurnBoard(pedidos);

    if (state.trackedCode) {
      const found = pedidos.find(
        (p) => p.codigo.toUpperCase() === state.trackedCode.toUpperCase(),
      );
      if (found) {
        renderTrackedOrder(found);
      }
    }

    dom.lastPollTime.textContent = new Date().toLocaleTimeString("es-CO");
    setConnectionStatus(true, "API conectada");
  } catch (error) {
    setConnectionStatus(false, "API sin conexión");
    if (!silentErrors) {
      showAlert(error.message, "error");
    }
  }
}

function startPolling() {
  dom.pollingIntervalLabel.textContent = String(POLLING_INTERVAL_MS / 1000);
  if (state.pollingTimer) {
    window.clearInterval(state.pollingTimer);
  }
  state.pollingTimer = window.setInterval(() => {
    pollOrders({ silentErrors: true });
  }, POLLING_INTERVAL_MS);
}

/* ==================== INICIALIZACIÓN ==================== */

function bindEvents() {
  dom.filterOnlyAvailable.addEventListener("change", async (event) => {
    state.onlyAvailable = event.target.checked;
    await loadCatalog({ silentErrors: false });
  });

  dom.orderForm.addEventListener("submit", handleOrderSubmit);
  dom.btnClearCart.addEventListener("click", clearCart);
  dom.trackingForm.addEventListener("submit", handleTrackingSearch);

  dom.btnRefreshAll.addEventListener("click", async () => {
    await Promise.all([
      loadCatalog({ silentErrors: false }),
      pollOrders({ silentErrors: false }),
    ]);
  });
}

async function init() {
  bindEvents();
  renderCart();
  await Promise.all([
    loadCatalog({ silentErrors: false }),
    pollOrders({ silentErrors: true }),
  ]);
  startPolling();
}

init();
