import "server-only";

import { adminGetJson } from "./admin-api";

export type CardOwner = {
  id: string;
  name: string;
  email: string | null;
  anonymous: boolean;
};

export type Card = {
  id: string;
  number: number;
  issuedAt: string;
  customer: CardOwner;
};

const cardsPath = "/api/admin/cards";

export function listCards(): Promise<Card[]> {
  return adminGetJson(cardsPath);
}
