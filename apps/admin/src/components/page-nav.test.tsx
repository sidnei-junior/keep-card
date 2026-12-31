import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { PageNav } from "./page-nav";

const hrefOf = (page: number) => `/list?page=${page}`;

describe("PageNav", () => {
  it.each([
    { page: 1, previous: undefined, next: "/list?page=2" },
    { page: 2, previous: "/list?page=1", next: "/list?page=3" },
    { page: 3, previous: "/list?page=2", next: undefined },
  ])("links around page $page", ({ page, previous, next }) => {
    render(<PageNav label="Páginas" page={page} pages={3} hrefOf={hrefOf} />);

    expect(screen.getByRole("navigation", { name: "Páginas" })).toHaveTextContent(`Página ${page} de 3`);
    for (const [name, href] of [
      ["Anterior", previous],
      ["Próxima", next],
    ] as const) {
      const link = screen.queryByRole("link", { name });
      if (href) {
        expect(link).toHaveAttribute("href", href);
      } else {
        expect(link).not.toBeInTheDocument();
      }
    }
  });

  it("disappears when everything fits in one page", () => {
    render(<PageNav label="Páginas" page={1} pages={1} hrefOf={hrefOf} />);

    expect(screen.queryByRole("navigation")).not.toBeInTheDocument();
  });
});
