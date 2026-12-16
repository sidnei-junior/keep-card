export const productColors = ["PINK", "BLUE", "BROWN", "YELLOW", "GREEN", "PURPLE", "AQUA", "LILAC"] as const;

export type ProductColor = (typeof productColors)[number];

export const colorNames: Record<ProductColor, string> = {
  PINK: "Rosa",
  BLUE: "Azul",
  BROWN: "Marrom",
  YELLOW: "Amarelo",
  GREEN: "Verde",
  PURPLE: "Roxo",
  AQUA: "Verde-água",
  LILAC: "Lilás",
};

export const colorSwatches: Record<ProductColor, string> = {
  PINK: "bg-flavour-pink",
  BLUE: "bg-flavour-blue",
  BROWN: "bg-flavour-brown",
  YELLOW: "bg-flavour-yellow",
  GREEN: "bg-flavour-green",
  PURPLE: "bg-flavour-purple",
  AQUA: "bg-flavour-aqua",
  LILAC: "bg-flavour-lilac",
};

/** For products the catalog no longer returns, so a chart never shows a blank segment. */
export const unknownSwatch = "bg-flavour-unknown";

export function isProductColor(value: unknown): value is ProductColor {
  return productColors.includes(value as ProductColor);
}

/** The first color no product uses yet, or the least used one, so a new flavour stands out from the others. */
export function nextColor(used: ProductColor[]): ProductColor {
  const uses = (color: ProductColor) => used.filter((usedColor) => usedColor === color).length;
  return productColors.reduce((best, color) => (uses(color) < uses(best) ? color : best));
}
