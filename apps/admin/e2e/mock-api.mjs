import { createServer } from "node:http";

const port = Number(process.env.MOCK_API_PORT ?? 3199);

const accounts = {
  "admin@store.test": {
    password: "admin-secret",
    account: { id: "a-1", name: "Admin E2E", email: "admin@store.test", role: "ADMIN" },
  },
  "ana@example.com": {
    password: "secret123",
    account: { id: "c-1", name: "Ana", email: "ana@example.com", role: "CUSTOMER" },
  },
};

const products = new Map(
  [
    { id: "p-1", name: "Dindin Uva", price: 300, stampValue: 100, rewardCost: null, active: true, color: "PURPLE" },
    { id: "p-2", name: "Dindin Morango", price: 300, stampValue: 100, rewardCost: 1000, active: true, color: "PINK" },
    { id: "p-3", name: "Picolé Prêmio", price: 250, stampValue: 0, rewardCost: 500, active: true, color: "YELLOW" },
  ].map((product, index) => [
    product.id,
    { ...product, productionCost: 180, createdAt: `2026-11-0${index + 1}T12:00:00Z` },
  ]),
);

const cards = [
  {
    id: "k-2",
    number: 2,
    issuedAt: "2026-11-30T15:00:00Z",
    stamps: 800,
    stampCapacity: 10,
    customer: { id: "c-1", name: "Ana", accountId: "c-1", email: "ana@example.com", phone: null, anonymous: false },
  },
  {
    id: "k-1",
    number: 1,
    issuedAt: "2026-11-29T15:00:00Z",
    stamps: 0,
    stampCapacity: 10,
    customer: { id: "c-9", name: "Bia Balcão", accountId: null, email: null, phone: "84998183984", anonymous: true },
  },
];

const purchases = [
  {
    id: "u-1",
    customer: cards[0].customer,
    purchasedOn: "2026-11-30",
    status: "ACTIVE",
    paymentStatus: "PAID",
    paidAt: "2026-11-30T03:00:00Z",
    items: [{ productId: "p-1", productName: "Dindin Uva", unitPrice: 300, stampValue: 100, quantity: 8 }],
    total: 2400,
    stamps: 800,
    createdAt: "2026-11-30T15:00:00Z",
    updatedAt: "2026-11-30T15:00:00Z",
  },
  ...Array.from({ length: 60 }, (_, index) => {
    const registeredAt = new Date(Date.UTC(2025, 0, 60 - index, 15)).toISOString();
    return {
      id: `u-old-${60 - index}`,
      customer: cards[1].customer,
      purchasedOn: registeredAt.slice(0, 10),
      status: "CANCELLED",
      paymentStatus: "UNCHECKED",
      paidAt: null,
      items: [{ productId: "p-1", productName: "Dindin Uva", unitPrice: 300, stampValue: 100, quantity: 1 }],
      total: 300,
      stamps: 100,
      createdAt: registeredAt,
      updatedAt: registeredAt,
    };
  }),
];

const cardCapacity = 1000;

const redemptions = [];

function redeemedBy(customerId) {
  return redemptions
    .filter((redemption) => redemption.customer.id === customerId && redemption.status === "ACTIVE")
    .reduce((sum, redemption) => sum + redemption.cost, 0);
}

function withRedeemed(customerCards) {
  let left = customerCards.length > 0 ? redeemedBy(customerCards[0].customer.id) : 0;
  return customerCards.map((card) => {
    const redeemed = Math.min(left, card.stamps);
    left -= redeemed;
    return { ...card, redeemed };
  });
}

function cardsOf(customerId) {
  return withRedeemed(cards.filter((card) => card.customer.id === customerId).sort((a, b) => a.number - b.number));
}

function available(customerId) {
  return cardsOf(customerId).reduce((sum, card) => sum + card.stamps - card.redeemed, 0);
}

function refreshCards(customer) {
  const earned = purchases
    .filter((purchase) => purchase.customer.id === customer.id && purchase.status === "ACTIVE")
    .reduce((sum, purchase) => sum + purchase.stamps, 0);
  const owned = () => cards.filter((card) => card.customer.id === customer.id).sort((a, b) => a.number - b.number);
  while (owned().length < Math.floor(earned / cardCapacity) + 1) {
    const number = Math.max(...cards.map((card) => card.number)) + 1;
    cards.unshift({
      id: `k-${number}`,
      number,
      issuedAt: new Date().toISOString(),
      stamps: 0,
      stampCapacity: 10,
      customer,
    });
  }
  let left = earned;
  owned().forEach((card, index, all) => {
    card.stamps = index === all.length - 1 ? left : Math.min(left, cardCapacity);
    left -= card.stamps;
  });
  return cardStates(customer.id);
}

function cardStates(customerId) {
  return cardsOf(customerId).map(({ id, number, stamps, redeemed, stampCapacity }) => ({
    id,
    number,
    stamps,
    redeemed,
    stampCapacity,
  }));
}

const chosenProducts = (url) =>
  new Set((new URL(url, "http://mock").searchParams.get("products") ?? "").split(",").filter(Boolean));

const counts = (chosen, productId) => chosen.size === 0 || chosen.has(productId);

function salesOf(month, chosen = new Set()) {
  const lines = purchases
    .filter((purchase) => purchase.status === "ACTIVE" && purchase.purchasedOn.startsWith(month))
    .flatMap(({ purchasedOn, items }) => items.map((item) => ({ ...item, day: purchasedOn })))
    .filter((line) => counts(chosen, line.productId));
  return {
    lines,
    quantity: lines.reduce((sum, line) => sum + line.quantity, 0),
    revenue: lines.reduce((sum, line) => sum + line.quantity * line.unitPrice, 0),
  };
}

function groupSales(lines, key) {
  const groups = new Map();
  for (const line of lines) {
    const group = groups.get(line[key]) ?? { quantity: 0, revenue: 0 };
    group.quantity += line.quantity;
    group.revenue += line.quantity * line.unitPrice;
    groups.set(line[key], group);
  }
  return [...groups].sort(([a], [b]) => a.localeCompare(b));
}

function salesSummary(month, chosen) {
  const { lines, quantity, revenue } = salesOf(month, chosen);
  const before = new Date(`${month}-01T00:00:00Z`);
  before.setUTCDate(0);
  const to = before.toISOString().slice(0, 10);
  const previous = salesOf(to.slice(0, 7), chosen);
  return {
    month,
    quantity,
    revenue,
    products: groupSales(salesOf(month).lines, "productId")
      .map(([productId, totals]) => ({ productId, name: products.get(productId).name, ...totals }))
      .sort((a, b) => b.quantity - a.quantity),
    days: groupSales(lines, "day").map(([day]) => ({
      day,
      sales: groupSales(
        lines.filter((line) => line.day === day),
        "productId",
      ).map(([productId, totals]) => ({ productId, ...totals })),
    })),
    previous: { from: `${to.slice(0, 7)}-01`, to, quantity: previous.quantity, revenue: previous.revenue },
  };
}

const production = new Map([
  [
    "2026-11-20",
    new Map([
      ["p-1", { quantity: 30, unitCost: 180 }],
      ["p-2", { quantity: 10, unitCost: 150 }],
    ]),
  ],
]);

const storeToday = () => new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(new Date());

function productionDay(day) {
  const entries = [...production.get(day)]
    .map(([productId, { quantity, unitCost }]) => ({
      productId,
      name: products.get(productId).name,
      quantity,
      unitCost,
      cost: quantity * unitCost,
    }))
    .sort((a, b) => a.name.localeCompare(b.name));
  const sum = (key) => entries.reduce((total, entry) => total + entry[key], 0);
  return { day, quantity: sum("quantity"), cost: sum("cost"), entries };
}

function productionMonth(month) {
  const days = [...production.keys()]
    .filter((day) => day.startsWith(month))
    .sort()
    .reverse()
    .map(productionDay);
  const sum = (key) => days.reduce((total, day) => total + day[key], 0);
  return { month, quantity: sum("quantity"), cost: sum("cost"), days };
}

function productionInsights(month, chosen) {
  const [year, monthNumber] = month.split("-").map(Number);
  const monthEnd = new Date(Date.UTC(year, monthNumber, 0)).toISOString().slice(0, 10);
  const last = monthEnd < storeToday() ? monthEnd : storeToday();
  const costOf = (productId) => products.get(productId)?.productionCost ?? 0;
  const stock = new Map();
  const change = (productId, quantity) => stock.set(productId, (stock.get(productId) ?? 0) + quantity);
  const madeOn = (day) =>
    [...(production.get(day) ?? new Map())]
      .filter(([productId]) => counts(chosen, productId))
      .map(([productId, { quantity, unitCost }]) => ({ productId, quantity, cost: quantity * unitCost }));
  const soldOn = (day) =>
    purchases
      .filter((purchase) => purchase.status === "ACTIVE" && purchase.purchasedOn === day)
      .flatMap(({ items }) => items)
      .filter((item) => counts(chosen, item.productId));
  const redeemedOn = (day) =>
    redemptions.filter(
      (redemption) =>
        redemption.status === "ACTIVE" &&
        redemption.createdAt.slice(0, 10) === day &&
        counts(chosen, redemption.productId),
    );
  const rewardsOf = (redeemed) => ({
    quantity: redeemed.length,
    cost: redeemed.reduce((sum, redemption) => sum + redemption.productionCost, 0),
  });
  const valued = () => {
    const entries = [...stock];
    return {
      quantity: entries.reduce((sum, [, quantity]) => sum + quantity, 0),
      value: entries.reduce((sum, [productId, quantity]) => sum + quantity * costOf(productId), 0),
    };
  };
  const allDays = [
    ...new Set([
      ...production.keys(),
      ...purchases.map((purchase) => purchase.purchasedOn),
      ...redemptions.map((redemption) => redemption.createdAt.slice(0, 10)),
    ]),
  ].sort();
  for (const day of allDays.filter((day) => day < `${month}-01`)) {
    madeOn(day).forEach(({ productId, quantity }) => change(productId, quantity));
    soldOn(day).forEach(({ productId, quantity }) => change(productId, -quantity));
    redeemedOn(day).forEach(({ productId }) => change(productId, -1));
  }
  const days = [];
  for (let date = new Date(`${month}-01T00:00:00Z`); date.toISOString().slice(0, 10) <= last;) {
    const day = date.toISOString().slice(0, 10);
    const made = madeOn(day);
    made.forEach(({ productId, quantity }) => change(productId, quantity));
    soldOn(day).forEach(({ productId, quantity }) => change(productId, -quantity));
    const redeemed = redeemedOn(day);
    redeemed.forEach(({ productId }) => change(productId, -1));
    days.push({ day, made, rewards: rewardsOf(redeemed), stock: valued() });
    date.setUTCDate(date.getUTCDate() + 1);
  }
  const monthMade = days.flatMap((day) => day.made);
  return {
    month,
    quantity: monthMade.reduce((sum, made) => sum + made.quantity, 0),
    cost: monthMade.reduce((sum, made) => sum + made.cost, 0),
    batches: days.filter((day) => day.made.length > 0).length,
    stock: days.at(-1)?.stock ?? { quantity: 0, value: 0 },
    soldCost: salesOf(month, chosen).lines.reduce((sum, line) => sum + line.quantity * costOf(line.productId), 0),
    rewards: {
      quantity: days.reduce((sum, day) => sum + day.rewards.quantity, 0),
      cost: days.reduce((sum, day) => sum + day.rewards.cost, 0),
    },
    days,
  };
}

const tokens = new Map(Object.values(accounts).map(({ account }) => [`token-${account.id}`, account]));

function send(response, status, body) {
  response.writeHead(status, { "Content-Type": "application/json" });
  response.end(JSON.stringify(body));
}

async function readJson(request) {
  const chunks = [];
  for await (const chunk of request) {
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString() || "{}");
}

createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/actuator/health") {
    return send(response, 200, { status: "UP" });
  }
  if (request.method === "POST" && request.url === "/api/auth/login") {
    const { email, password } = await readJson(request);
    const entry = accounts[email];
    if (!entry || entry.password !== password) {
      return send(response, 401, { status: 401, code: "invalid-credentials" });
    }
    const expiresAt = new Date(Date.now() + 60 * 60 * 1000).toISOString();
    return send(response, 200, { accessToken: `token-${entry.account.id}`, expiresAt, account: entry.account });
  }
  if (request.method === "GET" && request.url === "/api/auth/me") {
    const account = tokens.get((request.headers.authorization ?? "").replace("Bearer ", ""));
    return account ? send(response, 200, account) : send(response, 401, { status: 401 });
  }
  if (request.url?.startsWith("/api/admin/")) {
    const account = tokens.get((request.headers.authorization ?? "").replace("Bearer ", ""));
    if (!account) {
      return send(response, 401, { status: 401 });
    }
    if (account.role !== "ADMIN") {
      return send(response, 403, { status: 403 });
    }
  }
  if (request.method === "POST" && request.url === "/api/admin/purchases") {
    const { customerId, newCustomerName, newCustomerPhone, purchasedOn, items } = await readJson(request);
    const customer = newCustomerName
      ? {
          id: `c-${cards.length + 20}`,
          name: newCustomerName.trim(),
          accountId: null,
          email: null,
          phone: newCustomerPhone ? newCustomerPhone.replace(/\D/g, "") : null,
          anonymous: true,
        }
      : cards.find((card) => card.customer.id === customerId)?.customer;
    if (!customer) {
      return send(response, 404, { status: 404, code: "customer-not-found" });
    }
    const unavailable = items.find((item) => !products.get(item.productId)?.active);
    if (unavailable) {
      return send(response, 400, { status: 400, code: "product-unavailable", productId: unavailable.productId });
    }
    const lines = items.map(({ productId, quantity }) => {
      const product = products.get(productId);
      return {
        productId,
        productName: product.name,
        unitPrice: product.price,
        stampValue: product.stampValue,
        quantity,
      };
    });
    const now = new Date().toISOString();
    const purchase = {
      id: `u-${purchases.length + 1}`,
      customer,
      purchasedOn,
      status: "ACTIVE",
      paymentStatus: "UNCHECKED",
      paidAt: null,
      items: lines,
      total: lines.reduce((sum, line) => sum + line.unitPrice * line.quantity, 0),
      stamps: lines.reduce((sum, line) => sum + line.stampValue * line.quantity, 0),
      createdAt: now,
      updatedAt: now,
    };
    purchases.unshift(purchase);
    return send(response, 201, { purchase, cards: refreshCards(customer) });
  }
  const checking = request.url?.match(/^\/api\/admin\/purchases\/([^/]+)\/(pay|unpay)$/);
  if (request.method === "POST" && checking) {
    const purchase = purchases.find((candidate) => candidate.id === checking[1]);
    if (!purchase) {
      return send(response, 404, { status: 404, code: "purchase-not-found" });
    }
    if (purchase.status === "CANCELLED") {
      return send(response, 409, { status: 409, code: "purchase-cancelled" });
    }
    const paying = checking[2] === "pay";
    if (paying !== (purchase.paymentStatus === "PAID")) {
      purchase.paymentStatus = paying ? "PAID" : "UNCHECKED";
      purchase.paidAt = paying ? new Date().toISOString() : null;
      purchase.updatedAt = new Date().toISOString();
    }
    return send(response, 200, purchase);
  }
  const changing = request.url?.match(/^\/api\/admin\/purchases\/([^/]+)(\/cancel)?$/);
  if (changing && (request.method === "PUT" || (request.method === "POST" && changing[2]))) {
    const purchase = purchases.find((candidate) => candidate.id === changing[1]);
    if (!purchase) {
      return send(response, 404, { status: 404, code: "purchase-not-found" });
    }
    if (purchase.status === "CANCELLED") {
      return send(response, 409, { status: 409, code: "purchase-cancelled" });
    }
    if (changing[2]) {
      purchase.status = "CANCELLED";
    } else {
      const { purchasedOn, items } = await readJson(request);
      const copies = new Map(purchase.items.map((item) => [item.productId, item]));
      purchase.items = items.map(({ productId, quantity }) => {
        const copy = copies.get(productId);
        const product = products.get(productId);
        return copy
          ? { ...copy, quantity }
          : {
              productId,
              productName: product.name,
              unitPrice: product.price,
              stampValue: product.stampValue,
              quantity,
            };
      });
      purchase.purchasedOn = purchasedOn;
      purchase.total = purchase.items.reduce((sum, line) => sum + line.unitPrice * line.quantity, 0);
      purchase.stamps = purchase.items.reduce((sum, line) => sum + line.stampValue * line.quantity, 0);
    }
    purchase.updatedAt = new Date().toISOString();
    return send(response, 200, { purchase, cards: refreshCards(purchase.customer) });
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/purchases")) {
    const url = new URL(request.url, "http://mock");
    const purchaseId = url.pathname.match(/^\/api\/admin\/purchases\/([^/]+)$/)?.[1];
    if (purchaseId) {
      const purchase = purchases.find((candidate) => candidate.id === purchaseId);
      return purchase
        ? send(response, 200, purchase)
        : send(response, 404, { status: 404, code: "purchase-not-found" });
    }
    const payment = url.searchParams.get("payment");
    const day = url.searchParams.get("day");
    const page = Number(url.searchParams.get("page"));
    const size = Number(url.searchParams.get("size"));
    const matching = purchases
      .filter((purchase) => !payment || (purchase.status === "ACTIVE" && purchase.paymentStatus === payment))
      .filter((purchase) => !day || purchase.purchasedOn === day)
      .toSorted((a, b) => b.purchasedOn.localeCompare(a.purchasedOn));
    return send(response, 200, {
      purchases: matching.slice((page - 1) * size, page * size),
      page,
      size,
      total: matching.length,
    });
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/insights/sales?")) {
    const month = new URL(request.url, "http://mock").searchParams.get("month");
    return send(response, 200, salesSummary(month, chosenProducts(request.url)));
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/redemptions/rewards?")) {
    const customerId = new URL(request.url, "http://mock").searchParams.get("customerId");
    const customer = cards.find((card) => card.customer.id === customerId)?.customer;
    if (!customer) {
      return send(response, 404, { status: 404, code: "customer-not-found" });
    }
    if (customer.anonymous) {
      return send(response, 409, { status: 409, code: "customer-not-linked" });
    }
    const balance = available(customer.id);
    const rewards = [...products.values()]
      .filter((product) => product.active && product.rewardCost)
      .sort((a, b) => a.rewardCost - b.rewardCost)
      .map((product) => ({
        productId: product.id,
        name: product.name,
        cost: product.rewardCost,
        missing: Math.max(product.rewardCost - balance, 0),
      }));
    return send(response, 200, { available: balance, rewards });
  }
  if (request.method === "GET" && request.url === "/api/admin/redemptions") {
    return send(response, 200, redemptions);
  }
  if (request.method === "POST" && request.url === "/api/admin/redemptions") {
    const { customerId, productId } = await readJson(request);
    const customer = cards.find((card) => card.customer.id === customerId)?.customer;
    const product = products.get(productId);
    if (!customer) {
      return send(response, 404, { status: 404, code: "customer-not-found" });
    }
    if (customer.anonymous) {
      return send(response, 409, { status: 409, code: "customer-not-linked" });
    }
    if (!product?.active || !product.rewardCost) {
      return send(response, 400, { status: 400, code: "reward-unavailable" });
    }
    if (available(customer.id) < product.rewardCost) {
      return send(response, 409, { status: 409, code: "insufficient-stamps" });
    }
    const now = new Date().toISOString();
    const redemption = {
      id: `r-${redemptions.length + 1}`,
      customer,
      productId,
      productName: product.name,
      cost: product.rewardCost,
      productionCost: product.productionCost,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    };
    redemptions.unshift(redemption);
    return send(response, 201, { redemption, cards: cardStates(customer.id) });
  }
  const cancellingId = request.url?.match(/^\/api\/admin\/redemptions\/([^/]+)\/cancel$/)?.[1];
  if (request.method === "POST" && cancellingId) {
    const redemption = redemptions.find((candidate) => candidate.id === cancellingId);
    if (!redemption) {
      return send(response, 404, { status: 404, code: "redemption-not-found" });
    }
    if (redemption.status === "CANCELLED") {
      return send(response, 409, { status: 409, code: "redemption-cancelled" });
    }
    redemption.status = "CANCELLED";
    redemption.updatedAt = new Date().toISOString();
    return send(response, 200, { redemption, cards: cardStates(redemption.customer.id) });
  }
  if (request.method === "GET" && request.url === "/api/admin/cards") {
    const owners = [...new Set(cards.map((card) => card.customer.id))];
    const redeemed = new Map(owners.flatMap((owner) => cardsOf(owner).map((card) => [card.id, card.redeemed])));
    return send(
      response,
      200,
      cards.map((card) => ({ ...card, redeemed: redeemed.get(card.id) ?? 0 })),
    );
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/customers?")) {
    const query = new URL(request.url, "http://mock").searchParams.get("query")?.trim().toLowerCase() ?? "";
    const owners = new Map(cards.map((card) => [card.customer.id, card.customer]));
    const digits = query.replace(/\D/g, "");
    const found = [...owners.values()].filter(
      (owner) =>
        query &&
        (owner.name.toLowerCase().includes(query) ||
          owner.email?.includes(query) ||
          (digits.length >= 4 && owner.phone?.includes(digits))),
    );
    return send(response, 200, found);
  }
  const linkingId = request.url?.match(/^\/api\/admin\/customers\/([^/]+)\/link$/)?.[1];
  if (request.method === "POST" && linkingId) {
    const { accountId } = await readJson(request);
    const owners = cards.map((card) => card.customer);
    const owner = owners.find((customer) => customer.id === linkingId);
    if (!owner) {
      return send(response, 404, { status: 404, code: "customer-not-found" });
    }
    if (!owner.anonymous) {
      return send(response, 409, { status: 409, code: "customer-already-linked" });
    }
    const account = owners.find((customer) => customer.accountId === accountId);
    if (!account) {
      return send(response, 404, { status: 404, code: "account-not-found" });
    }
    owners
      .filter((customer) => customer.id === linkingId)
      .forEach((customer) => Object.assign(customer, { accountId, email: account.email, anonymous: false }));
    return send(response, 200, owner);
  }
  if (request.method === "POST" && request.url === "/api/admin/cards") {
    const { customerId, customerName, customerPhone } = await readJson(request);
    const existing = cards.find((card) => card.customer.id === customerId)?.customer;
    if (customerId && !existing) {
      return send(response, 404, { status: 404, code: "customer-not-found" });
    }
    const customer = existing ?? {
      id: `c-${cards.length + 10}`,
      name: customerName.trim(),
      accountId: null,
      email: null,
      phone: customerPhone ? customerPhone.replace(/\D/g, "") : null,
      anonymous: true,
    };
    const card = {
      id: `k-${cards.length + 1}`,
      number: cards.length + 1,
      issuedAt: new Date().toISOString(),
      stamps: 0,
      stampCapacity: 10,
      customer,
    };
    cards.unshift(card);
    return send(response, 201, card);
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/production/insights")) {
    const month = new URL(request.url, "http://mock").searchParams.get("month") ?? storeToday().slice(0, 7);
    return send(response, 200, productionInsights(month, chosenProducts(request.url)));
  }
  if (request.method === "GET" && request.url?.startsWith("/api/admin/production")) {
    const month = new URL(request.url, "http://mock").searchParams.get("month") ?? storeToday().slice(0, 7);
    return send(response, 200, productionMonth(month));
  }
  const productionDate = request.url?.match(/^\/api\/admin\/production\/(\d{4}-\d{2}-\d{2})$/)?.[1];
  if (request.method === "PUT" && productionDate) {
    if (productionDate > storeToday()) {
      return send(response, 400, { status: 400, code: "production-date-in-future" });
    }
    const { entries } = await readJson(request);
    const unknown = entries.find((entry) => !products.has(entry.productId));
    if (unknown) {
      return send(response, 400, { status: 400, code: "product-not-found", productId: unknown.productId });
    }
    const before = production.get(productionDate) ?? new Map();
    const day = new Map(
      entries
        .filter((entry) => entry.quantity > 0)
        .map(({ productId, quantity }) => [
          productId,
          { quantity, unitCost: before.get(productId)?.unitCost ?? products.get(productId).productionCost },
        ]),
    );
    production.set(productionDate, day);
    const saved = productionDay(productionDate);
    if (day.size === 0) {
      production.delete(productionDate);
    }
    return send(response, 200, saved);
  }
  if (request.method === "GET" && request.url === "/api/admin/products") {
    return send(response, 200, [...products.values()]);
  }
  const productId = request.url?.match(/^\/api\/admin\/products\/([^/]+)$/)?.[1];
  if (request.method === "GET" && productId) {
    const product = products.get(productId);
    return product ? send(response, 200, product) : send(response, 404, { status: 404, code: "product-not-found" });
  }
  const creating = request.method === "POST" && request.url === "/api/admin/products";
  if (creating || (request.method === "PUT" && productId)) {
    const id = creating ? `p-${products.size + 1}` : productId;
    if (!creating && !products.has(id)) {
      return send(response, 404, { status: 404, code: "product-not-found" });
    }
    const { name, price, stampValue, rewardCost = null, active, color, productionCost } = await readJson(request);
    const nameTaken = [...products.values()].some(
      (product) => product.id !== id && product.name.toLowerCase() === name.trim().toLowerCase(),
    );
    if (nameTaken) {
      return send(response, 409, { status: 409, code: "product-name-taken" });
    }
    const createdAt = products.get(id)?.createdAt ?? new Date().toISOString();
    const product = { id, name: name.trim(), price, stampValue, rewardCost, active, color, productionCost, createdAt };
    products.set(id, product);
    return send(response, creating ? 201 : 200, product);
  }
  return send(response, 404, { status: 404 });
}).listen(port, () => {
  process.stdout.write(`mock API listening on ${port}\n`);
});
